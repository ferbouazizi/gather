package com.gather.app.data;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.List;

public final class TableCommittees {
    private static final String SELECT = "SELECT c.*, p.full_name AS leader_name,"
            + " (SELECT COUNT(*) FROM committee_members k WHERE k.committee_id = c.id) AS member_count,"
            + " (SELECT COUNT(*) FROM tasks t WHERE t.committee_id = c.id AND t.status <> 'done') AS open_tasks"
            + " FROM committees c LEFT JOIN people p ON p.id = c.leader_id ";

    private TableCommittees() { }

    private static Committee read(Cursor c) {
        Committee k = new Committee();
        k.id = Sql.text(c, "id");
        k.orgId = Sql.text(c, "org_id");
        k.name = Sql.text(c, "name");
        k.description = Sql.text(c, "description");
        k.leaderId = Sql.text(c, "leader_id");
        k.leaderName = Sql.text(c, "leader_name");
        k.memberCount = Sql.integer(c, "member_count");
        k.openTasks = Sql.integer(c, "open_tasks");
        k.version = Sql.integer(c, "version");
        return k;
    }

    public static List<Committee> of(SQLiteDatabase db, String orgId) {
        return Sql.list(db, SELECT + "WHERE c.org_id = ? ORDER BY c.name COLLATE NOCASE", TableCommittees::read, orgId);
    }

    public static Committee find(SQLiteDatabase db, String id) {
        return Sql.first(db, SELECT + "WHERE c.id = ?", TableCommittees::read, id);
    }

    public static boolean leadsOne(SQLiteDatabase db, String me, String orgId) {
        return Sql.number(db, "SELECT COUNT(*) FROM committees WHERE org_id = ? AND leader_id = ?", orgId, me) > 0;
    }
}
