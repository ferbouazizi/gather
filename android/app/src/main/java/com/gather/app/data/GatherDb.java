package com.gather.app.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Local database. One file per user: nobody sees the data of the previous account,
 * and changes waiting to be sent survive a change of account.
 */
public class GatherDb extends SQLiteOpenHelper {
    private static final int VERSION = 2;

    private static final String ORGANIZERS = "event_id TEXT, user_id TEXT, PRIMARY KEY (event_id, user_id)";

    /** Copies of the server tables: name -> columns. Replaced at each synchronization. */
    static final Map<String, String> MIRRORS = new LinkedHashMap<>();

    static {
        MIRRORS.put("role_permissions", "role_id TEXT, permission_id TEXT, PRIMARY KEY (role_id, permission_id)");
        MIRRORS.put("preferences", "user_id TEXT PRIMARY KEY, notify_tasks INTEGER, notify_events INTEGER,"
                + " notify_announcements INTEGER, reminder_hours INTEGER");
        MIRRORS.put("organizations", "id TEXT PRIMARY KEY, name TEXT, tagline TEXT, description TEXT, category TEXT,"
                + " university TEXT, visibility TEXT, invite_code TEXT, member_count INTEGER, version INTEGER, created_at INTEGER");
        MIRRORS.put("memberships", "id TEXT PRIMARY KEY, org_id TEXT, user_id TEXT, role_id TEXT, status TEXT,"
                + " joined_at INTEGER, created_at INTEGER, UNIQUE (org_id, user_id)");
        MIRRORS.put("people", "id TEXT PRIMARY KEY, full_name TEXT, email TEXT, university TEXT, bio TEXT, avatar_id TEXT,"
                + " version INTEGER");
        MIRRORS.put("committees", "id TEXT PRIMARY KEY, org_id TEXT, name TEXT, description TEXT, leader_id TEXT,"
                + " version INTEGER, created_at INTEGER");
        MIRRORS.put("committee_members", "committee_id TEXT, user_id TEXT, PRIMARY KEY (committee_id, user_id)");
        MIRRORS.put("events", "id TEXT PRIMARY KEY, org_id TEXT, title TEXT, description TEXT, location TEXT,"
                + " latitude REAL, longitude REAL, starts_at INTEGER, ends_at INTEGER, capacity INTEGER, open_to_all INTEGER,"
                + " other_registered INTEGER, status TEXT,"
                + " image_id TEXT, version INTEGER, created_at INTEGER");
        MIRRORS.put("event_organizers", ORGANIZERS);
        MIRRORS.put("event_registrations", "event_id TEXT, user_id TEXT, registered_at INTEGER, attended INTEGER,"
                + " PRIMARY KEY (event_id, user_id)");
        MIRRORS.put("tasks", "id TEXT PRIMARY KEY, org_id TEXT, committee_id TEXT, event_id TEXT, title TEXT,"
                + " description TEXT, assignee_id TEXT, priority INTEGER, status TEXT, due_at INTEGER,"
                + " completed_at INTEGER, created_by TEXT, version INTEGER, created_at INTEGER");
        MIRRORS.put("announcements", "id TEXT PRIMARY KEY, org_id TEXT, author_id TEXT, title TEXT, body TEXT,"
                + " important INTEGER, version INTEGER, created_at INTEGER");
        MIRRORS.put("memory_entries", "id TEXT PRIMARY KEY, org_id TEXT, title TEXT, description TEXT, category TEXT,"
                + " auto_kind TEXT, occurred_at INTEGER, event_id TEXT, image_id TEXT, attendance_count INTEGER,"
                + " tasks_done INTEGER, author_id TEXT, version INTEGER, created_at INTEGER");
        MIRRORS.put("memory_people", "entry_id TEXT, user_id TEXT, PRIMARY KEY (entry_id, user_id)");
        MIRRORS.put("resources", "id TEXT PRIMARY KEY, org_id TEXT, title TEXT, url TEXT, description TEXT,"
                + " category TEXT, added_by TEXT, version INTEGER, created_at INTEGER");
        MIRRORS.put("notifications", "id TEXT PRIMARY KEY, org_id TEXT, type TEXT, actor TEXT, subject TEXT,"
                + " target_id TEXT, is_read INTEGER, created_at INTEGER");
    }

    private static GatherDb current;
    private static String currentName;

    public GatherDb(Context c, String fileName) {
        super(c, fileName, null, VERSION);
    }

    private static String fileName(String userId) {
        return "gather_" + userId + ".db";
    }

    /** The database of the connected user. */
    public static synchronized GatherDb get(Context c) {
        String name = fileName(new Session(c).userId());
        if (!name.equals(currentName)) {
            current = new GatherDb(c.getApplicationContext(), name);
            currentName = name;
        }
        return current;
    }

    /**
     * Logout: empties every table, unless something was never sent (then nothing is erased: false).
     * The file itself is not closed or deleted, because a screen may still be reading it.
     */
    public boolean eraseIfAllSent() {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            if (DatabaseUtils.queryNumEntries(db, "sync_queue") > 0) {
                return false;
            }
            for (String table : MIRRORS.keySet()) {
                db.delete(table, null, null);
            }
            db.setTransactionSuccessful();
            return true;
        } finally {
            db.endTransaction();
        }
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        db.enableWriteAheadLogging(); // the screen can read while a synchronization writes
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        for (Map.Entry<String, String> t : MIRRORS.entrySet()) {
            db.execSQL("CREATE TABLE " + t.getKey() + " (" + t.getValue() + ")");
        }
        db.execSQL("CREATE INDEX tasks_org ON tasks(org_id)");
        db.execSQL("CREATE INDEX events_org ON events(org_id, starts_at)");
        // Only on the phone: what still has to be sent, in order.
        db.execSQL("CREATE TABLE sync_queue (seq INTEGER PRIMARY KEY AUTOINCREMENT, op_id TEXT NOT NULL UNIQUE,"
                + " type TEXT NOT NULL, payload TEXT NOT NULL, subject TEXT NOT NULL, status TEXT NOT NULL DEFAULT 'pending',"
                + " code TEXT NOT NULL DEFAULT '', created_at INTEGER NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Columns are added, nothing is dropped: changes waiting in sync_queue survive the update of the app.
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE people ADD COLUMN avatar_id TEXT");
            db.execSQL("ALTER TABLE organizations ADD COLUMN university TEXT");
            db.execSQL("ALTER TABLE events ADD COLUMN open_to_all INTEGER");
            db.execSQL("ALTER TABLE events ADD COLUMN other_registered INTEGER");
            db.execSQL("CREATE TABLE event_organizers (" + ORGANIZERS + ")");
        }
    }

    /**
     * Replaces the local copies with the server's picture, in one transaction.
     * Refused (false) while changes wait in the queue: they would disappear from the screen.
     */
    public boolean applySnapshot(JSONObject tables) throws JSONException {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            if (SyncQueue.count(db, "pending") > 0) {
                return false;
            }
            for (String table : MIRRORS.keySet()) {
                JSONArray rows = tables.getJSONArray(table);
                db.delete(table, null, null);
                String[] columns = columns(db, table);
                for (int i = 0; i < rows.length(); i++) {
                    JSONObject row = rows.getJSONObject(i);
                    ContentValues v = new ContentValues();
                    for (String column : columns) {
                        Object value = row.opt(column);
                        if (value == null || value == JSONObject.NULL) {
                            v.putNull(column);
                        } else {
                            v.put(column, value.toString()); // SQLite converts according to the column type
                        }
                    }
                    db.insertOrThrow(table, null, v);
                }
            }
            db.setTransactionSuccessful();
            return true;
        } finally {
            db.endTransaction();
        }
    }

    private static String[] columns(SQLiteDatabase db, String table) {
        try (Cursor c = db.rawQuery("SELECT * FROM " + table + " LIMIT 0", null)) {
            return c.getColumnNames();
        }
    }
}
