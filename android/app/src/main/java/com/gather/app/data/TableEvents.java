package com.gather.app.data;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.List;

public final class TableEvents {
    private static final String SELECT = "SELECT e.*, o.name AS org_name,"
            + " (SELECT COUNT(*) FROM event_registrations r WHERE r.event_id = e.id) + COALESCE(e.other_registered, 0) AS registered,"
            + " (SELECT COUNT(*) FROM event_registrations r WHERE r.event_id = e.id AND r.attended = 1) AS attended,"
            + " EXISTS(SELECT 1 FROM event_registrations r WHERE r.event_id = e.id AND r.user_id = ?) AS mine,"
            + " EXISTS(SELECT 1 FROM event_organizers x WHERE x.event_id = e.id AND x.user_id = ?) AS organizing,"
            + " NOT EXISTS(SELECT 1 FROM memberships m WHERE m.org_id = e.org_id AND m.user_id = ? AND m.status = 'active') AS guest,"
            + " (SELECT COUNT(*) FROM tasks t WHERE t.event_id = e.id) AS tasks_total,"
            + " (SELECT COUNT(*) FROM tasks t WHERE t.event_id = e.id AND t.status = 'done') AS tasks_done"
            + " FROM events e JOIN organizations o ON o.id = e.org_id ";

    private TableEvents() { }

    private static Event read(Cursor c) {
        Event e = new Event();
        e.id = Sql.text(c, "id");
        e.orgId = Sql.text(c, "org_id");
        e.orgName = Sql.text(c, "org_name");
        e.title = Sql.text(c, "title");
        e.description = Sql.text(c, "description");
        e.location = Sql.text(c, "location");
        e.latitude = Sql.realOrNull(c, "latitude");
        e.longitude = Sql.realOrNull(c, "longitude");
        e.startsAt = Sql.num(c, "starts_at");
        e.endsAt = Sql.num(c, "ends_at");
        e.capacity = Sql.numOrNull(c, "capacity");
        e.status = Sql.text(c, "status");
        e.imageId = Sql.text(c, "image_id");
        e.version = Sql.integer(c, "version");
        e.registered = Sql.integer(c, "registered");
        e.attended = Sql.integer(c, "attended");
        e.iAmRegistered = Sql.flag(c, "mine");
        e.iOrganize = Sql.flag(c, "organizing");
        e.guest = Sql.flag(c, "guest");
        e.openToAll = Sql.flag(c, "open_to_all");
        e.tasksTotal = Sql.integer(c, "tasks_total");
        e.tasksDone = Sql.integer(c, "tasks_done");
        return e;
    }

    /** Events whose list of organizers contains me (table event_organizers). */
    public static List<Event> organizedByMe(SQLiteDatabase db, String me) {
        return Sql.list(db, SELECT + "WHERE organizing = 1", TableEvents::read, me, me, me);
    }

    /** Events I registered for (table event_registrations). */
    public static List<Event> attendedByMe(SQLiteDatabase db, String me) {
        return Sql.list(db, SELECT + "WHERE mine = 1", TableEvents::read, me, me, me);
    }

    /** Administrators manage all the events of their organization, an organizer only their own. */
    public static boolean canManage(SQLiteDatabase db, String me, Event e, String permission) {
        return e.iOrganize || TableOrganizations.can(db, me, e.orgId, permission);
    }

    /** orgId null = events of all my organizations, and events open to every student. */
    public static List<Event> list(SQLiteDatabase db, String me, String orgId) {
        return orgId == null
                ? Sql.list(db, SELECT + "ORDER BY e.starts_at", TableEvents::read, me, me, me)
                : Sql.list(db, SELECT + "WHERE e.org_id = ? ORDER BY e.starts_at", TableEvents::read, me, me, me, orgId);
    }

    public static Event find(SQLiteDatabase db, String me, String id) {
        return Sql.first(db, SELECT + "WHERE e.id = ?", TableEvents::read, me, me, me, id);
    }

    /** Events I attend or organize that have not started: the ones that deserve a reminder. */
    public static List<Event> myUpcoming(SQLiteDatabase db, String me, long now) {
        return Sql.list(db, SELECT + "WHERE e.status = 'planned' AND e.starts_at > CAST(? AS INTEGER) AND (mine = 1 OR organizing = 1)"
                + " ORDER BY e.starts_at", TableEvents::read, me, me, me, String.valueOf(now));
    }
}
