package com.gather.app.sync;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.net.ConnectivityManager;
import android.net.Network;

import com.gather.app.data.GatherDb;
import com.gather.app.data.Notice;
import com.gather.app.data.Session;
import com.gather.app.data.SyncQueue;
import com.gather.app.data.TableNotices;
import com.gather.app.notify.Notifier;
import com.gather.app.notify.Reminders;
import com.gather.app.util.Async;
import com.gather.app.util.Images;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Synchronization = 1. PUSH the queue, in order   2. PULL what the server knows now.
 * Started: after each local change, when the network comes back, by a timer while the app is open,
 * by the "synchronize" button, and by SyncJob when the app is closed.
 */
public class SyncManager {
    public enum State { IDLE, RUNNING, OFFLINE, SESSION_EXPIRED }

    private static SyncManager instance;

    private final Context context;
    /** One single thread: two synchronizations can never mix. */
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final List<Runnable> listeners = new ArrayList<>(); // used on the main thread only
    private volatile State state = State.IDLE;
    private final Object syncLock = new Object();
    private boolean scheduled;

    private SyncManager(Context c) {
        context = c.getApplicationContext();
    }

    public static synchronized SyncManager get(Context c) {
        if (instance == null) {
            instance = new SyncManager(c);
        }
        return instance;
    }

    public State state() { return state; }

    /** The listener runs on the main thread each time data or state changed. */
    public void addListener(Runnable r) { listeners.add(r); }

    public void removeListener(Runnable r) { listeners.remove(r); }

    private void tellScreens() {
        Async.onScreen(() -> {
            for (Runnable r : new ArrayList<>(listeners)) {
                r.run();
            }
        });
    }

    public void watchNetwork() {
        ConnectivityManager network = context.getSystemService(ConnectivityManager.class);
        network.registerDefaultNetworkCallback(new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(Network n) { request(); }

            @Override
            public void onLost(Network n) { setState(State.OFFLINE); }
        });
    }

    /** Called after each action of the user. */
    public void localChange() {
        tellScreens();
        Reminders.plan(context);
        request();
    }

    /** Several requests in a row become one synchronization. */
    public synchronized void request() {
        if (scheduled || new Session(context).token() == null) {
            return;
        }
        scheduled = true;
        worker.execute(() -> {
            synchronized (this) {
                scheduled = false;
            }
            runNow();
        });
    }

    private void setState(State s) {
        state = s;
        tellScreens();
    }

    /** One complete synchronization, on the current (background) thread. Returns true if it succeeded. */
    public boolean runNow() {
        synchronized (syncLock) { // never the same lock as request(): the screen must not wait for the network
            return synchronize();
        }
    }

    /** Waits for the synchronization in progress, then runs the action while no other one can start. */
    public void whileStopped(Runnable action) {
        synchronized (syncLock) {
            action.run();
        }
    }

    private boolean synchronize() {
        Session session = new Session(context);
        if (session.token() == null) {
            return false;
        }
        setState(State.RUNNING);
        try {
            GatherDb db = GatherDb.get(context);
            ApiClient api = new ApiClient(context);
            Set<String> known = noticeIds(db);
            boolean first = session.lastSync() == 0;
            int attempts = 0;
            do { // if the user acts while we download, send that too and download again
                push(api, db.getWritableDatabase());
            } while (!db.applySnapshot(api.get("sync_pull.php").getJSONObject("tables")) && ++attempts < 5);
            session.setLastSync(System.currentTimeMillis() / 1000);
            Reminders.plan(context);
            if (!first) {
                announceNew(db, known);
            }
            setState(State.IDLE);
            return true;
        } catch (ApiException e) {
            if (e.http == 401) {
                session.expire(); // the queue stays; it leaves after the next login
                setState(State.SESSION_EXPIRED);
            } else {
                setState(State.OFFLINE);
            }
        } catch (IOException | JSONException e) {
            setState(State.OFFLINE);
            SyncJob.retryWhenOnline(context);
        }
        return false;
    }

    /** Sends the waiting actions. If the connection breaks, they all stay in the queue. */
    private void push(ApiClient api, SQLiteDatabase db) throws IOException, ApiException, JSONException {
        JSONArray batch = new JSONArray();
        for (SyncQueue.Op op : SyncQueue.pending(db)) {
            if (op.type.equals("image.upload")) {
                send(api, db, batch); // keep the order
                batch = new JSONArray();
                sendImage(api, db, op);
                continue;
            }
            batch.put(new JSONObject().put("op_id", op.opId).put("type", op.type).put("payload", op.payload));
            if (batch.length() == 50) {
                send(api, db, batch);
                batch = new JSONArray();
            }
        }
        send(api, db, batch);
    }

    private void send(ApiClient api, SQLiteDatabase db, JSONArray batch) throws IOException, ApiException, JSONException {
        if (batch.length() == 0) {
            return;
        }
        JSONArray results = api.post("sync_push.php", new JSONObject().put("operations", batch)).getJSONArray("results");
        for (int i = 0; i < results.length(); i++) {
            JSONObject r = results.getJSONObject(i);
            if (r.getString("status").equals("applied")) {
                SyncQueue.remove(db, r.getString("op_id"));
            } else {
                SyncQueue.refuse(db, r.getString("op_id"), r.getString("status"), r.getString("code"));
            }
        }
    }

    private void sendImage(ApiClient api, SQLiteDatabase db, SyncQueue.Op op) throws IOException, ApiException {
        String id = op.payload.optString("id");
        try {
            api.upload("image_upload.php?id=" + id + (op.payload.has("org_id") ? "&org_id=" + op.payload.optString("org_id") : ""), Images.file(context, id));
            SyncQueue.remove(db, op.opId);
        } catch (ApiException e) {
            if (e.http == 401) {
                throw e;
            }
            SyncQueue.refuse(db, op.opId, "rejected", e.code);
        }
    }

    private static Set<String> noticeIds(GatherDb db) {
        Set<String> ids = new HashSet<>();
        for (Notice n : TableNotices.list(db.getReadableDatabase())) {
            ids.add(n.id);
        }
        return ids;
    }

    private void announceNew(GatherDb db, Set<String> known) {
        for (Notice n : TableNotices.list(db.getReadableDatabase())) {
            if (!n.read && !known.contains(n.id)) {
                Notifier.show(context, n, TableNotices.preferences(db.getReadableDatabase()));
            }
        }
    }
}
