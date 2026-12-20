package com.gather.app.data;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.List;

public final class TableTasks {
    private static final String SELECT = "SELECT t.*, o.name AS org_name, p.full_name AS assignee_name,"
            + " c.name AS committee_name, e.title AS event_title FROM tasks t"
            + " JOIN organizations o ON o.id = t.org_id LEFT JOIN people p ON p.id = t.assignee_id"
            + " LEFT JOIN committees c ON c.id = t.committee_id LEFT JOIN events e ON e.id = t.event_id ";

    private TableTasks() { }

    private static Task read(Cursor c) {
        Task t = new Task();
        t.id = Sql.text(c, "id");
        t.orgId = Sql.text(c, "org_id");
        t.orgName = Sql.text(c, "org_name");
        t.committeeId = Sql.text(c, "committee_id");
        t.committeeName = Sql.text(c, "committee_name");
        t.eventId = Sql.text(c, "event_id");
        t.eventTitle = Sql.text(c, "event_title");
        t.title = Sql.text(c, "title");
        t.description = Sql.text(c, "description");
        t.assigneeId = Sql.text(c, "assignee_id");
        t.assigneeName = Sql.text(c, "assignee_name");
        t.priority = Sql.integer(c, "priority");
        t.status = Sql.text(c, "status");
        t.dueAt = Sql.numOrNull(c, "due_at");
        t.createdBy = Sql.text(c, "created_by");
        t.version = Sql.integer(c, "version");
        t.createdAt = Sql.num(c, "created_at");
        return t;
    }

    public static List<Task> assignedTo(SQLiteDatabase db, String me) {
        return Sql.list(db, SELECT + "WHERE t.assignee_id = ?", TableTasks::read, me);
    }

    public static List<Task> ofOrg(SQLiteDatabase db, String orgId) {
        return Sql.list(db, SELECT + "WHERE t.org_id = ?", TableTasks::read, orgId);
    }

    public static List<Task> ofEvent(SQLiteDatabase db, String eventId) {
        return Sql.list(db, SELECT + "WHERE t.event_id = ? ORDER BY t.status = 'done', t.due_at", TableTasks::read, eventId);
    }

    public static List<Task> ofCommittee(SQLiteDatabase db, String committeeId) {
        return Sql.list(db, SELECT + "WHERE t.committee_id = ? ORDER BY t.status = 'done', t.due_at", TableTasks::read, committeeId);
    }

    public static Task find(SQLiteDatabase db, String id) {
        return Sql.first(db, SELECT + "WHERE t.id = ?", TableTasks::read, id);
    }

    /** Administrators manage all tasks, a leader those of a committee they lead, an organizer those of their event. */
    public static boolean canManage(SQLiteDatabase db, String me, Task t) {
        if (TableOrganizations.can(db, me, t.orgId, "tasks.manage")) {
            return true;
        }
        if (t.eventId != null && Sql.number(db, "SELECT COUNT(*) FROM event_organizers WHERE event_id = ? AND user_id = ?", t.eventId, me) > 0) {
            return true;
        }
        return t.committeeId != null && TableOrganizations.can(db, me, t.orgId, "tasks.committee")
                && Sql.number(db, "SELECT COUNT(*) FROM committees WHERE id = ? AND leader_id = ?", t.committeeId, me) > 0;
    }
}
