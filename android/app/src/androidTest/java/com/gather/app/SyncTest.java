package com.gather.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.gather.app.data.Actions;
import com.gather.app.data.Event;
import com.gather.app.data.GatherDb;
import com.gather.app.data.Insights;
import com.gather.app.data.Organization;
import com.gather.app.data.Session;
import com.gather.app.data.SyncQueue;
import com.gather.app.data.TableEvents;
import com.gather.app.data.TableMembers;
import com.gather.app.data.TableMemory;
import com.gather.app.data.TableOrganizations;
import com.gather.app.data.TableTasks;
import com.gather.app.data.Task;
import com.gather.app.sync.Account;
import com.gather.app.sync.ApiClient;
import com.gather.app.sync.ApiException;
import com.gather.app.sync.SyncManager;
import com.gather.app.util.Dates;
import com.gather.app.util.Images;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;
import java.util.UUID;

/**
 * SQLite + PHP + MariaDB together, on the emulator. Needs the test server (scripts/test-all.ps1 starts it);
 * it uses the database "gather_test", never the demo data.
 */
@RunWith(AndroidJUnit4.class)
public class SyncTest {
    private static final String SERVER = "http://10.0.2.2:8099/api/";
    private static final String NOBODY = "http://10.0.2.2:9/"; // refuses connections: like being offline

    private Context c;
    private Session session;
    private Actions actions;
    private SyncManager sync;
    private String email;

    @Before
    public void newAccount() throws Exception {
        c = InstrumentationRegistry.getInstrumentation().getTargetContext();
        session = new Session(c);
        session.close();
        session.setServer(SERVER);
        email = UUID.randomUUID() + "@test.tn";
        Account.register(c, "Test Person", email, "", "Password1");
        actions = new Actions(c);
        sync = SyncManager.get(c);
    }

    @After
    public void clean() {
        session.setServer(SERVER);
        sync.runNow();
        for (SyncQueue.Op op : SyncQueue.all(db())) {
            SyncQueue.remove(db(), op.opId);
        }
        Account.logout(c);
        session.setServer(Session.DEFAULT_SERVER);
    }

    private SQLiteDatabase db() { return GatherDb.get(c).getWritableDatabase(); }

    private Organization organization(String name) {
        Organization o = new Organization();
        o.name = name;
        return o;
    }

    @Test
    public void offlineWorkIsKeptThenSentOnce() {
        session.setServer(NOBODY);
        Organization o = organization("Offline club");
        actions.saveOrganization(o);
        Task t = new Task();
        t.orgId = o.id;
        t.title = "Written without network";
        t.assigneeId = session.userId();
        actions.saveTask(t);
        actions.setTaskStatus(t, "done");

        assertNotNull("visible immediately", TableTasks.find(db(), t.id));
        assertEquals(3, SyncQueue.count(db(), "pending"));
        assertFalse(sync.runNow());
        assertEquals("a failed synchronization loses nothing", 3, SyncQueue.count(db(), "pending"));

        session.setServer(SERVER);
        assertTrue(sync.runNow());
        assertEquals(0, SyncQueue.all(db()).size());
        assertTrue(TableTasks.find(db(), t.id).isDone());
        Organization fromServer = TableOrganizations.find(db(), session.userId(), o.id);
        assertEquals("admin", fromServer.myRole);
        assertEquals("the server created the code", 8, fromServer.inviteCode.length());
        assertEquals("foundation remembered by the server", 1, TableMemory.list(db(), o.id).size());
        assertEquals("no duplicate", 1, TableOrganizations.mine(db(), session.userId()).size());
    }

    @Test
    public void conflictKeepsBothVersionsUntilTheUserDecides() throws Exception {
        Organization o = organization("First name");
        actions.saveOrganization(o);
        assertTrue(sync.runNow());
        // Another device changes it...
        JSONObject op = new JSONObject().put("op_id", UUID.randomUUID().toString()).put("type", "org.save").put("payload",
                new JSONObject().put("id", o.id).put("name", "Other device").put("category", "other")
                        .put("visibility", "public").put("base_version", 1));
        new ApiClient(c).post("sync_push.php", new JSONObject().put("operations", new JSONArray().put(op)));
        // ...and this phone, which does not know it yet, changes it too.
        o.version = 1;
        o.name = "This phone";
        session.setServer(NOBODY);
        actions.saveOrganization(o);
        session.setServer(SERVER);
        assertTrue(sync.runNow());
        assertEquals("Other device", TableOrganizations.find(db(), session.userId(), o.id).name);
        SyncQueue.Op waiting = SyncQueue.all(db()).get(0);
        assertEquals("conflict", waiting.status);
        SyncQueue.retry(db(), waiting); // "keep my version"
        assertTrue(sync.runNow());
        assertEquals("This phone", TableOrganizations.find(db(), session.userId(), o.id).name);
        assertEquals(0, SyncQueue.all(db()).size());
    }

    @Test
    public void refusedActionIsReportedAndUndone() {
        Organization o = organization("Solo");
        actions.saveOrganization(o);
        assertTrue(sync.runNow());
        session.setServer(NOBODY);
        o.myStatus = "active";
        actions.leave(o); // forbidden: last administrator
        session.setServer(SERVER);
        assertTrue(sync.runNow());
        assertEquals("last_admin", SyncQueue.all(db()).get(0).code);
        assertTrue("still a member", TableOrganizations.find(db(), session.userId(), o.id).isMine());
    }

    @Test
    public void eventReadinessAttendanceAndInsightsUseRealRows() {
        Organization o = organization("Numbers");
        actions.saveOrganization(o);
        Event e = new Event();
        e.orgId = o.id;
        e.title = "Workshop";
        e.startsAt = Dates.now() - 600;
        e.endsAt = Dates.now() + 600;
        actions.saveEvent(e);
        for (int i = 0; i < 2; i++) {
            Task t = new Task();
            t.orgId = o.id;
            t.eventId = e.id;
            t.title = "Task " + i;
            actions.saveTask(t);
            if (i == 0) {
                actions.setTaskStatus(t, "done");
            }
        }
        actions.register(e, true);
        Event local = TableEvents.find(db(), session.userId(), e.id);
        assertEquals(50, local.readiness());
        assertTrue(local.iAmRegistered);
        com.gather.app.data.Member me = com.gather.app.data.TableMembers.person(db(), session.userId());
        actions.setAttendance(e, me, true);
        actions.setEventStatus(e, "completed");
        assertTrue(sync.runNow());
        assertEquals(0, SyncQueue.all(db()).size());
        Insights s = Insights.of(db(), o.id, Dates.now());
        assertEquals(1, s.eventsHeld);
        assertEquals(100, s.attendanceRate);
        assertEquals(1, s.tasksDone);
        assertEquals(2, s.tasksTotal);
        assertEquals("founded + event", 2, s.memories);
    }

    @Test
    public void pictureIsUploadedThenDownloaded() throws Exception {
        Organization o = organization("Pictures");
        actions.saveOrganization(o);
        String id = UUID.randomUUID().toString();
        try (FileOutputStream out = new FileOutputStream(Images.file(c, id))) {
            Bitmap.createBitmap(20, 10, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 80, out);
        }
        long size = Images.file(c, id).length();
        actions.uploadImage(id, o.id);
        assertTrue(sync.runNow());
        assertEquals(0, SyncQueue.all(db()).size());
        File copy = new File(c.getCacheDir(), id);
        new ApiClient(c).download("image.php?id=" + id, copy);
        assertEquals(size, copy.length());
        copy.delete();
    }

    private String picture() throws Exception {
        File photo = new File(c.getCacheDir(), "test-photo.jpg");
        try (FileOutputStream out = new FileOutputStream(photo)) {
            Bitmap.createBitmap(900, 600, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 80, out);
        }
        String id = Images.importFrom(c, Uri.fromFile(photo), true);
        photo.delete();
        return id;
    }

    private String myPicture() { return TableMembers.person(db(), session.userId()).avatarId; }

    @Test
    public void profilePictureWorksOfflineAndSurvivesANewLogin() throws Exception {
        String first = picture();
        Bitmap square = BitmapFactory.decodeFile(Images.file(c, first).getPath());
        assertEquals(512, square.getWidth());
        assertEquals(512, square.getHeight());
        session.setServer(NOBODY);
        actions.setAvatar(first);
        assertEquals("visible at once", first, myPicture());
        assertFalse(sync.runNow());
        session.setServer(SERVER);
        assertTrue(sync.runNow());
        assertEquals(0, SyncQueue.all(db()).size());
        assertEquals("kept by the server", first, myPicture());

        String second = picture();
        actions.setAvatar(second);
        assertTrue(sync.runNow());
        Account.logout(c);
        Account.login(c, email, "Password1");
        assertEquals("still there after a new login", second, myPicture());
        File copy = new File(c.getCacheDir(), second);
        new ApiClient(c).download("image.php?id=" + second, copy);
        assertTrue(copy.length() > 0);
        copy.delete();

        actions.setAvatar(null);
        assertTrue(sync.runNow());
        assertNull("back to the initials", myPicture());
    }

    @Test
    public void organizingAndAttendingAreDifferent() {
        String me = session.userId();
        Organization o = organization("Two relations");
        actions.saveOrganization(o);
        Event mine = event(o, "I organize"), other = event(o, "I attend");
        actions.setOrganizer(other, TableMembers.person(db(), me), false);
        actions.register(other, true);
        for (int round = 0; round < 2; round++) { // first on the phone only, then as the server answers
            assertEquals("[I organize]", TableEvents.organizedByMe(db(), me).toString());
            assertEquals("[I attend]", TableEvents.attendedByMe(db(), me).toString());
            assertEquals("both deserve a reminder", 2, TableEvents.myUpcoming(db(), me, Dates.now()).size());
            assertTrue(TableEvents.find(db(), me, mine.id).openToAll);
            assertTrue(sync.runNow());
            assertEquals(0, SyncQueue.all(db()).size());
        }
        assertEquals(1, TableMembers.organizers(db(), mine.id).size());
    }

    /** When the alarm rings, the reminder appears for an organizer and for a participant, but for nobody else. */
    @Test
    public void reminderReachesOrganizersAndParticipants() throws Exception {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            InstrumentationRegistry.getInstrumentation().getUiAutomation()
                    .grantRuntimePermission(c.getPackageName(), android.Manifest.permission.POST_NOTIFICATIONS);
        }
        Organization o = organization("Reminders");
        actions.saveOrganization(o);
        Event e = event(o, "Reminder event");
        assertTrue("organizer", reminded(e));
        actions.setOrganizer(e, TableMembers.person(db(), session.userId()), false);
        assertFalse("no relation anymore", reminded(e));
        actions.register(e, true);
        assertTrue("participant", reminded(e));
    }

    private boolean reminded(Event e) throws Exception {
        android.app.NotificationManager m = c.getSystemService(android.app.NotificationManager.class);
        m.cancelAll();
        Thread.sleep(300);
        new com.gather.app.notify.ReminderReceiver().onReceive(c, new android.content.Intent("reminder").putExtra("id", e.id));
        Thread.sleep(700);
        boolean shown = java.util.Arrays.stream(m.getActiveNotifications()).anyMatch(n -> n.getId() == e.id.hashCode());
        m.cancelAll();
        return shown;
    }

    private Event event(Organization o, String title) {
        Event e = new Event();
        e.orgId = o.id;
        e.title = title;
        e.startsAt = Dates.now() + 86400;
        e.endsAt = e.startsAt + 3600;
        e.openToAll = true;
        actions.saveEvent(e);
        return e;
    }

    /** The update of the app must not lose what was not sent yet. */
    @Test
    public void updateOfTheLocalDatabaseKeepsUnsentWork() {
        String name = "update-test.db";
        c.deleteDatabase(name);
        SQLiteDatabase old = c.openOrCreateDatabase(name, Context.MODE_PRIVATE, null);
        for (String table : new String[]{"people", "organizations", "events"}) {
            old.execSQL("CREATE TABLE " + table + " (id TEXT PRIMARY KEY)");
        }
        old.execSQL("CREATE TABLE sync_queue (op_id TEXT)");
        old.execSQL("INSERT INTO sync_queue VALUES ('not sent yet')");
        old.setVersion(1);
        old.close();
        try (GatherDb updated = new GatherDb(c, name)) {
            SQLiteDatabase db = updated.getWritableDatabase();
            assertEquals(1, android.database.DatabaseUtils.queryNumEntries(db, "sync_queue"));
            db.execSQL("UPDATE people SET avatar_id = NULL");
            db.execSQL("UPDATE organizations SET university = ''");
            db.execSQL("UPDATE events SET open_to_all = 0, other_registered = 0");
            assertEquals(0, android.database.DatabaseUtils.queryNumEntries(db, "event_organizers"));
        }
        c.deleteDatabase(name);
    }

    @Test
    public void sessionSurvivesAndPasswordIsNeverStored() throws Exception {
        assertNotNull(new Session(c).token());
        for (File f : new File(c.getApplicationInfo().dataDir, "shared_prefs").listFiles()) {
            String content = new String(java.nio.file.Files.readAllBytes(f.toPath()));
            assertFalse(f.getName(), content.contains("Password1"));
        }
        try {
            Account.login(c, email, "wrong-1234");
            throw new AssertionError("a wrong password must be refused");
        } catch (ApiException e) {
            assertEquals("bad_login", e.code);
        }
    }

    @Test
    public void logoutErasesLocalDataOnlyWhenEverythingWasSent() throws Exception {
        String user = session.userId();
        session.setServer(NOBODY);
        actions.saveOrganization(organization("Unsent"));
        Account.logout(c);
        assertNull(session.userId());
        assertTrue("unsent work stays", c.getDatabasePath("gather_" + user + ".db").exists());
        session.setServer(SERVER);
        Account.login(c, email, "Password1"); // same person again: the work leaves now
        assertEquals(0, SyncQueue.all(db()).size());
        assertEquals("Unsent", TableOrganizations.mine(db(), user).get(0).name);
        SQLiteDatabase before = db();
        Account.logout(c);
        assertEquals("local copy erased", 0, TableOrganizations.mine(before, user).size());
        Account.login(c, email, "Password1");
        assertEquals("and downloaded again", 1, TableOrganizations.mine(db(), user).size());
    }

    /** Logging out used to close the database under a synchronization in progress: the app crashed. */
    @Test
    public void logoutDuringSynchronizationsIsSafe() throws Exception {
        String user = session.userId();
        actions.saveOrganization(organization("Busy"));
        SyncManager.get(c).runNow();
        java.util.concurrent.atomic.AtomicReference<Throwable> problem = new java.util.concurrent.atomic.AtomicReference<>();
        for (int round = 0; round < 8; round++) {
            SQLiteDatabase open = db();
            java.util.concurrent.atomic.AtomicBoolean stop = new java.util.concurrent.atomic.AtomicBoolean();
            Runnable sync = () -> { while (!stop.get()) { SyncManager.get(c).runNow(); } };
            Runnable screen = () -> { while (!stop.get()) { TableOrganizations.mine(open, user); } };
            Thread[] busy = {new Thread(sync), new Thread(sync), new Thread(screen)};
            for (Thread t : busy) {
                t.setUncaughtExceptionHandler((x, e) -> problem.set(e));
                t.start();
            }
            Thread.sleep(40L * round); // each round interrupts the synchronization at another moment
            Account.logout(c);
            stop.set(true);
            for (Thread t : busy) {
                t.join();
            }
            assertNull("no crash", problem.get());
            assertNull(session.userId());
            assertEquals("nothing written after logout", 0, TableOrganizations.mine(open, user).size());
            Account.login(c, email, "Password1");
        }
    }
}
