package com.gather.app.data;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.List;

public final class TableAnnouncements {
    private static final String SELECT = "SELECT a.*, o.name AS org_name, p.full_name AS author_name FROM announcements a"
            + " JOIN organizations o ON o.id = a.org_id LEFT JOIN people p ON p.id = a.author_id ";

    private TableAnnouncements() { }

    private static Announcement read(Cursor c) {
        Announcement a = new Announcement();
        a.id = Sql.text(c, "id");
        a.orgId = Sql.text(c, "org_id");
        a.orgName = Sql.text(c, "org_name");
        a.authorId = Sql.text(c, "author_id");
        a.authorName = Sql.text(c, "author_name");
        a.title = Sql.text(c, "title");
        a.body = Sql.text(c, "body");
        a.important = Sql.flag(c, "important");
        a.version = Sql.integer(c, "version");
        a.createdAt = Sql.num(c, "created_at");
        return a;
    }

    public static List<Announcement> list(SQLiteDatabase db, String orgId) {
        return orgId == null
                ? Sql.list(db, SELECT + "ORDER BY a.created_at DESC", TableAnnouncements::read)
                : Sql.list(db, SELECT + "WHERE a.org_id = ? ORDER BY a.created_at DESC", TableAnnouncements::read, orgId);
    }

    public static Announcement find(SQLiteDatabase db, String id) {
        return Sql.first(db, SELECT + "WHERE a.id = ?", TableAnnouncements::read, id);
    }
}
