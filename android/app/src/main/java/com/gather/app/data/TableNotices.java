package com.gather.app.data;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.List;

public final class TableNotices {
    private TableNotices() { }

    private static Notice read(Cursor c) {
        Notice n = new Notice();
        n.id = Sql.text(c, "id");
        n.orgId = Sql.text(c, "org_id");
        n.orgName = Sql.text(c, "org_name");
        n.type = Sql.text(c, "type");
        n.actor = Sql.text(c, "actor");
        n.subject = Sql.text(c, "subject");
        n.targetId = Sql.text(c, "target_id");
        n.read = Sql.flag(c, "is_read");
        n.createdAt = Sql.num(c, "created_at");
        return n;
    }

    public static List<Notice> list(SQLiteDatabase db) {
        return Sql.list(db, "SELECT n.*, o.name AS org_name FROM notifications n LEFT JOIN organizations o"
                + " ON o.id = n.org_id ORDER BY n.created_at DESC", TableNotices::read);
    }

    public static int unread(SQLiteDatabase db) {
        return Sql.number(db, "SELECT COUNT(*) FROM notifications WHERE is_read = 0");
    }

    public static Preferences preferences(SQLiteDatabase db) {
        Preferences p = Sql.first(db, "SELECT * FROM preferences", c -> {
            Preferences x = new Preferences();
            x.tasks = Sql.flag(c, "notify_tasks");
            x.events = Sql.flag(c, "notify_events");
            x.announcements = Sql.flag(c, "notify_announcements");
            x.reminderHours = Sql.integer(c, "reminder_hours");
            return x;
        });
        return p == null ? new Preferences() : p;
    }
}
