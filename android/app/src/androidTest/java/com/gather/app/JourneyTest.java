package com.gather.app;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.hasDescendant;
import static androidx.test.espresso.matcher.ViewMatchers.hasSibling;
import static androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom;
import static androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility;
import static androidx.test.espresso.matcher.ViewMatchers.Visibility.VISIBLE;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withParent;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.junit.Assert.assertNotEquals;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.view.View;
import android.widget.ProgressBar;

import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.ViewAssertion;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.gather.app.data.Actions;
import com.gather.app.data.Event;
import com.gather.app.data.Member;
import com.gather.app.data.Organization;
import com.gather.app.data.Session;
import com.gather.app.data.TableMembers;
import com.gather.app.data.Task;
import com.gather.app.util.Dates;
import com.google.android.material.chip.Chip;
import com.gather.app.data.SyncQueue;
import com.gather.app.data.GatherDb;
import com.gather.app.sync.Account;
import com.gather.app.sync.SyncManager;
import com.gather.app.ui.HomeActivity;
import com.gather.app.ui.WelcomeActivity;

import org.hamcrest.Description;
import org.hamcrest.Matcher;
import org.hamcrest.TypeSafeMatcher;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** A complete journey through the real screens: register, create an organization, an event and a task, finish it. */
@RunWith(AndroidJUnit4.class)
public class JourneyTest {
    private Context c;

    @Before
    public void disconnected() {
        c = InstrumentationRegistry.getInstrumentation().getTargetContext();
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            InstrumentationRegistry.getInstrumentation().getUiAutomation()
                    .grantRuntimePermission(c.getPackageName(), Manifest.permission.POST_NOTIFICATIONS);
        }
        new Session(c).close();
        new Session(c).setServer("http://10.0.2.2:8099/api/");
    }

    @After
    public void clean() {
        if (new Session(c).isOpen()) {
            Account.logout(c);
        }
        new Session(c).setServer(Session.DEFAULT_SERVER);
    }

    /** Waits for background work: tries again until it passes, 10 seconds at most. */
    private static void see(Matcher<View> what) { eventually(what, matches(withEffectiveVisibility(VISIBLE))); }

    private static void absent(String title) { eventually(withText(title), doesNotExist()); }

    private static void eventually(Matcher<View> what, ViewAssertion expected) {
        long end = System.currentTimeMillis() + 10_000;
        while (true) {
            try {
                onView(what).check(expected);
                return;
            } catch (Throwable t) {
                if (System.currentTimeMillis() > end) {
                    throw t;
                }
                android.os.SystemClock.sleep(150);
            }
        }
    }

    private static String textOf(int id) {
        String[] text = new String[1];
        onView(withId(id)).check((view, missing) -> text[0] = ((android.widget.TextView) view).getText().toString());
        return text[0];
    }

    private static Matcher<View> progress(int expected) {
        return new TypeSafeMatcher<View>() {
            @Override
            protected boolean matchesSafely(View v) { return v instanceof ProgressBar && ((ProgressBar) v).getProgress() == expected; }

            @Override
            public void describeTo(Description d) { d.appendText("ProgressBar at " + expected); }
        };
    }

    private static void type(int field, String text) {
        onView(withId(field)).perform(scrollTo(), replaceText(text), closeSoftKeyboard());
    }

    private static void press(int button) { onView(withId(button)).perform(scrollTo(), click()); }

    private String s(int id) { return c.getString(id); }

    private void section(int label) {
        see(allOf(withId(R.id.label), withText(s(label))));
        onView(allOf(withId(R.id.label), withText(s(label)))).perform(scrollTo(), click());
    }

    @Test
    public void fromRegistrationToAFinishedTask() {
        ActivityScenario.launch(new Intent(c, WelcomeActivity.class));
        onView(withId(R.id.create)).perform(click());
        // The form explains mistakes and does not continue.
        type(R.id.name, "Journey Person");
        type(R.id.email, "not-an-email");
        type(R.id.password, "Password1");
        type(R.id.confirm, "Password1");
        press(R.id.submit);
        see(withText(s(R.string.err_email)));
        type(R.id.email, UUID.randomUUID() + "@test.tn");
        press(R.id.submit);
        see(allOf(withId(R.id.greeting), withText(containsString("Journey"))));

        press(R.id.start_create);
        type(R.id.name, "Journey Club");
        press(R.id.save);
        see(allOf(withId(R.id.name), withText("Journey Club")));

        section(R.string.events);
        see(withId(R.id.add));
        onView(withId(R.id.add)).perform(click());
        type(R.id.title, "Launch night");
        press(R.id.save);
        see(allOf(withId(R.id.title), withText("Launch night")));
        onView(allOf(withId(R.id.title), withText("Launch night"))).perform(click());
        see(allOf(withId(R.id.countdown), withText(containsString("min")))); // the Timer is running
        String before = textOf(R.id.countdown);
        android.os.SystemClock.sleep(2500);
        assertNotEquals("the countdown changes every second", before, textOf(R.id.countdown));
        press(R.id.register);
        see(withText(s(R.string.unregister)));

        press(R.id.add_task);
        type(R.id.title, "Book the room");
        press(R.id.save);
        see(withText("0 %"));
        see(allOf(withId(R.id.value), progress(0)));
        onView(withId(R.id.done)).perform(scrollTo(), click());
        see(withText("100 %"));
        see(allOf(withId(R.id.value), progress(100))); // the ProgressBar follows the task

        pressBack();
        pressBack();
        section(R.string.memory);
        see(withText(c.getString(R.string.auto_founded, "Journey Club"))); // written by the server, after the sync

        long end = System.currentTimeMillis() + 10_000;
        while (!SyncQueue.all(GatherDb.get(c).getReadableDatabase()).isEmpty()) {
            if (System.currentTimeMillis() > end) {
                throw new AssertionError("the queue should be empty");
            }
            android.os.SystemClock.sleep(150);
        }
    }

    @Test
    public void wrongPasswordShowsAMessage() {
        ActivityScenario.launch(new Intent(c, WelcomeActivity.class));
        onView(withId(R.id.login)).perform(click());
        type(R.id.email, "nobody@test.tn");
        type(R.id.password, "Password1");
        press(R.id.submit);
        see(withText(s(R.string.err_bad_login)));
    }

    /** A chip of one of the two parts of the Events page, found through the title of that part. */
    private void filter(int part, int chip) {
        onView(allOf(withId(chip), withParent(hasSibling(hasDescendant(withText(part)))))).perform(click());
    }

    private Actions account() throws Exception {
        Account.register(c, "Filter Person", UUID.randomUUID() + "@test.tn", "", "Password1");
        return new Actions(c);
    }

    private SQLiteDatabase db() { return GatherDb.get(c).getWritableDatabase(); }

    @Test
    public void theTwoPartsOfTheEventsPageHaveIndependentFilters() throws Exception {
        Actions actions = account();
        Organization o = new Organization();
        o.name = "Filter club";
        actions.saveOrganization(o);
        Member me = TableMembers.person(db(), new Session(c).userId());
        List<Event> going = new ArrayList<>();
        for (String title : new String[]{"Organise next", "Organise before", "Attend next", "Attend before"}) {
            Event e = new Event();
            e.orgId = o.id;
            e.title = title;
            e.startsAt = Dates.now() + (title.endsWith("next") ? 90_000 : -90_000);
            e.endsAt = e.startsAt + 3600;
            actions.saveEvent(e);
            if (title.startsWith("Attend")) {
                actions.setOrganizer(e, me, false);
                going.add(e);
            }
        }
        SyncManager.get(c).runNow(); // nothing is still travelling...
        new Session(c).setServer("http://10.0.2.2:9/"); // ...and offline, the local picture does not change anymore
        for (Event e : going) { // written directly: the server refuses registrations once an event has started
            db().execSQL("INSERT INTO event_registrations VALUES (?, ?, ?, 0)", new Object[]{e.id, me.userId, Dates.now()});
        }
        ActivityScenario.launch(new Intent(c, HomeActivity.class));
        onView(withId(R.id.tab_events)).perform(click());
        see(withText("Organise next"));
        see(withText("Organise before"));

        filter(R.string.events_organize, R.id.past);
        see(withText("Organise before"));
        absent("Organise next");
        see(withText("Attend next")); // the second part did not move

        filter(R.string.events_attend, R.id.upcoming);
        see(withText("Attend next"));
        absent("Attend before");
        see(withText("Organise before"));
        absent("Organise next");

        filter(R.string.events_organize, R.id.all);
        see(withText("Organise next"));
        see(withText("Organise before"));
        onView(withText("Organise next")).perform(click());
        see(allOf(withId(R.id.title), withText("Organise next"))); // the details open
        for (SyncQueue.Op op : SyncQueue.all(db())) {
            SyncQueue.remove(db(), op.opId);
        }
    }

    @Test
    public void emptyEventsPageExplainsWhatToDo() throws Exception {
        account();
        ActivityScenario.launch(new Intent(c, HomeActivity.class));
        onView(withId(R.id.tab_events)).perform(click());
        see(withText(R.string.no_organized));
        filter(R.string.events_attend, R.id.past);
        see(withText(R.string.no_attended_past));
        see(withText(R.string.no_organized));
    }

    @Test
    public void taskFilters() throws Exception {
        Actions actions = account();
        Organization o = new Organization();
        o.name = "Task club";
        actions.saveOrganization(o);
        for (String title : new String[]{"Task now", "Task overdue", "Task finished"}) {
            Task t = new Task();
            t.orgId = o.id;
            t.title = title;
            t.assigneeId = new Session(c).userId();
            t.dueAt = Dates.now() + (title.endsWith("now") ? 90_000 : -90_000);
            actions.saveTask(t);
            if (title.endsWith("finished")) {
                actions.setTaskStatus(t, "done");
            }
        }
        ActivityScenario.launch(new Intent(c, HomeActivity.class));
        onView(withId(R.id.tab_tasks)).perform(click());
        String[] titles = {"Task now", "Task overdue", "Task finished"};
        for (String title : titles) { // "All" is selected at the start
            see(withText(title));
        }
        int[] chips = {R.string.current, R.string.late, R.string.done_tasks};
        for (int i = 0; i < 3; i++) {
            onView(allOf(withText(chips[i]), isAssignableFrom(Chip.class))).perform(click());
            for (int j = 0; j < 3; j++) {
                if (i == j) {
                    see(withText(titles[j]));
                } else {
                    absent(titles[j]);
                }
            }
        }
    }
}
