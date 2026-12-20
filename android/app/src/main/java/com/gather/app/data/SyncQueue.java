package com.gather.app.data;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Table sync_queue: the actions made on the phone and not yet accepted by the server.
 * pending  = will be sent;  conflict = somebody changed the item first;  rejected = refused by the server.
 * A refused action is kept until the user chooses to retry or discard it: nothing is lost silently.
 */
public final class SyncQueue {
    private SyncQueue() { }

    public static class Op {
        public long seq;
        public String opId, type, subject, status, code;
        public JSONObject payload;
        public long createdAt;
    }

    public static void add(SQLiteDatabase db, String type, JSONObject payload, String subject) {
        ContentValues v = new ContentValues();
        v.put("op_id", UUID.randomUUID().toString());
        v.put("type", type);
        v.put("payload", payload.toString());
        v.put("subject", subject);
        v.put("created_at", System.currentTimeMillis() / 1000);
        db.insertOrThrow("sync_queue", null, v);
    }

    private static List<Op> read(SQLiteDatabase db, String where) {
        List<Op> list = new ArrayList<>();
        try (Cursor c = db.rawQuery("SELECT * FROM sync_queue " + where + " ORDER BY seq", null)) {
            while (c.moveToNext()) {
                Op op = new Op();
                op.seq = Sql.num(c, "seq");
                op.opId = Sql.text(c, "op_id");
                op.type = Sql.text(c, "type");
                op.subject = Sql.text(c, "subject");
                op.status = Sql.text(c, "status");
                op.code = Sql.text(c, "code");
                op.createdAt = Sql.num(c, "created_at");
                op.payload = new JSONObject(Sql.text(c, "payload"));
                list.add(op);
            }
        } catch (JSONException e) {
            throw new IllegalStateException("The queue only contains JSON written by add()", e);
        }
        return list;
    }

    public static List<Op> all(SQLiteDatabase db) { return read(db, ""); }

    public static List<Op> pending(SQLiteDatabase db) { return read(db, "WHERE status = 'pending'"); }

    public static int count(SQLiteDatabase db, String status) {
        return (int) DatabaseUtils.queryNumEntries(db, "sync_queue", "status = ?", new String[]{status});
    }

    /** Ids of the items with unsent changes; the lists show a small mark next to them. */
    public static Set<String> touchedIds(SQLiteDatabase db) {
        Set<String> ids = new HashSet<>();
        for (Op op : pending(db)) {
            for (String key : new String[]{"id", "event_id", "org_id", "committee_id"}) {
                if (op.payload.has(key)) {
                    ids.add(op.payload.optString(key));
                    break;
                }
            }
        }
        return ids;
    }

    public static void remove(SQLiteDatabase db, String opId) {
        db.delete("sync_queue", "op_id = ?", new String[]{opId});
    }

    public static void refuse(SQLiteDatabase db, String opId, String status, String code) {
        ContentValues v = new ContentValues();
        v.put("status", status);
        v.put("code", code);
        db.update("sync_queue", v, "op_id = ?", new String[]{opId});
    }

    /**
     * "Keep my version": the same change is sent again as a new action, this time
     * starting from the version the server has now.
     */
    public static void retry(SQLiteDatabase db, Op op) {
        JSONObject p = op.payload;
        try {
            if (p.optInt("base_version") > 0) {
                p.put("base_version", currentVersion(db, op));
            }
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        ContentValues v = new ContentValues();
        v.put("op_id", UUID.randomUUID().toString());
        v.put("payload", p.toString());
        v.put("status", "pending");
        v.put("code", "");
        db.update("sync_queue", v, "seq = ?", new String[]{String.valueOf(op.seq)});
    }

    /** 0 when the item was deleted in the meantime: retrying then creates it again. */
    private static int currentVersion(SQLiteDatabase db, Op op) {
        String table;
        switch (op.type) {
            case "org.save": table = "organizations"; break;
            case "committee.save": table = "committees"; break;
            case "event.save": table = "events"; break;
            case "task.save": table = "tasks"; break;
            case "announcement.save": table = "announcements"; break;
            case "memory.save": table = "memory_entries"; break;
            case "resource.save": table = "resources"; break;
            default: table = "people"; break;
        }
        try (Cursor c = db.rawQuery("SELECT version FROM " + table + " WHERE id = ?",
                new String[]{op.payload.optString("id")})) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }
}
