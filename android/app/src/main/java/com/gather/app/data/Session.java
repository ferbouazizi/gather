package com.gather.app.data;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Who is connected. Kept in SharedPreferences (file persistence), private to the app and excluded from
 * backups, so the user stays logged in. The password itself is never stored on the phone.
 */
public class Session {
    /** 10.0.2.2 is how the emulator calls the computer it runs on. */
    public static final String DEFAULT_SERVER = "http://10.0.2.2/gather/api/";
    private final SharedPreferences prefs;

    public Session(Context c) {
        prefs = c.getApplicationContext().getSharedPreferences("session", Context.MODE_PRIVATE);
    }

    public void open(String token, String userId, String email) {
        prefs.edit().putString("token", token).putString("user", userId).putString("email", email).apply();
    }

    public void close() {
        prefs.edit().remove("token").remove("user").remove("last_sync").apply();
    }

    /** The server no longer accepts the token. The user id stays, so the local data and queue stay too. */
    public void expire() {
        prefs.edit().remove("token").apply();
    }

    public String token() { return prefs.getString("token", null); }

    public String userId() { return prefs.getString("user", null); }

    public String email() { return prefs.getString("email", ""); }

    public boolean isOpen() { return userId() != null; }

    public String server() { return prefs.getString("server", DEFAULT_SERVER); }

    public void setServer(String url) { prefs.edit().putString("server", url).apply(); }

    public long lastSync() { return prefs.getLong("last_sync", 0); }

    public void setLastSync(long t) { prefs.edit().putLong("last_sync", t).apply(); }
}
