package com.gather.app.data;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.List;

public final class TableResources {
    private TableResources() { }

    private static Resource read(Cursor c) {
        Resource r = new Resource();
        r.id = Sql.text(c, "id");
        r.orgId = Sql.text(c, "org_id");
        r.title = Sql.text(c, "title");
        r.url = Sql.text(c, "url");
        r.description = Sql.text(c, "description");
        r.category = Sql.text(c, "category");
        r.addedBy = Sql.text(c, "added_by");
        r.addedByName = Sql.text(c, "added_by_name");
        r.version = Sql.integer(c, "version");
        r.createdAt = Sql.num(c, "created_at");
        return r;
    }

    public static List<Resource> list(SQLiteDatabase db, String orgId) {
        return Sql.list(db, "SELECT r.*, p.full_name AS added_by_name FROM resources r LEFT JOIN people p"
                + " ON p.id = r.added_by WHERE r.org_id = ? ORDER BY r.created_at DESC", TableResources::read, orgId);
    }
}
