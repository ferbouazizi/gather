package com.gather.app.sync;

import android.content.Context;

import com.gather.app.data.GatherDb;
import com.gather.app.data.Session;
import com.gather.app.notify.Reminders;
import com.gather.app.util.Images;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;

/** Register, log in, log out. Background thread only. */
public final class Account {
    private Account() { }

    public static void login(Context c, String email, String password) throws IOException, ApiException, JSONException {
        open(c, new ApiClient(c).post("login.php", new JSONObject().put("email", email).put("password", password)));
    }

    public static void register(Context c, String name, String email, String university, String password)
            throws IOException, ApiException, JSONException {
        open(c, new ApiClient(c).post("register.php", new JSONObject().put("full_name", name).put("email", email)
                .put("university", university).put("password", password)));
    }

    private static void open(Context c, JSONObject answer) throws JSONException {
        JSONObject user = answer.getJSONObject("user");
        new Session(c).open(answer.getString("token"), user.getString("id"), user.getString("email"));
        SyncManager.get(c).runNow(); // first download, so that the home screen is not empty
        SyncJob.scheduleRegular(c);
    }

    /**
     * Ends the session. The local copy is erased, EXCEPT when changes were never sent:
     * then the file stays, and they leave the next time this person logs in.
     */
    public static void logout(Context c) {
        Session s = new Session(c);
        try {
            new ApiClient(c).post("logout.php", new JSONObject());
        } catch (IOException | ApiException e) {
            // Offline: the token is forgotten here and expires by itself on the server.
        }
        SyncManager.get(c).whileStopped(() -> {
            SyncJob.cancel(c);
            Reminders.cancelAll(c);
            GatherDb db = GatherDb.get(c);
            s.close(); // first: a synchronization that was waiting now finds nobody, and does nothing
            if (db.eraseIfAllSent()) {
                Images.deleteAll(c);
            }
        });
    }
}
