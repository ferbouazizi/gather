package com.gather.app.data;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.List;

public final class TableMemory {
    private static final String SELECT = "SELECT m.*, p.full_name AS author_name FROM memory_entries m"
            + " LEFT JOIN people p ON p.id = m.author_id ";

    private TableMemory() { }

    private static MemoryEntry read(Cursor c) {
        MemoryEntry m = new MemoryEntry();
        m.id = Sql.text(c, "id");
        m.orgId = Sql.text(c, "org_id");
        m.title = Sql.text(c, "title");
        m.description = Sql.text(c, "description");
        m.category = Sql.text(c, "category");
        m.autoKind = Sql.text(c, "auto_kind");
        m.occurredAt = Sql.num(c, "occurred_at");
        m.eventId = Sql.text(c, "event_id");
        m.imageId = Sql.text(c, "image_id");
        m.attendance = Sql.numOrNull(c, "attendance_count");
        m.tasksDone = Sql.numOrNull(c, "tasks_done");
        m.authorId = Sql.text(c, "author_id");
        m.authorName = Sql.text(c, "author_name");
        m.version = Sql.integer(c, "version");
        return m;
    }

    public static List<MemoryEntry> list(SQLiteDatabase db, String orgId) {
        return Sql.list(db, SELECT + "WHERE m.org_id = ? ORDER BY m.occurred_at DESC", TableMemory::read, orgId);
    }

    public static MemoryEntry find(SQLiteDatabase db, String id) {
        MemoryEntry m = Sql.first(db, SELECT + "WHERE m.id = ?", TableMemory::read, id);
        if (m != null) {
            m.people = TableMembers.ofMemory(db, id);
        }
        return m;
    }
}
