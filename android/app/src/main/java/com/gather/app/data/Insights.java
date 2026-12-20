package com.gather.app.data;

import android.database.sqlite.SQLiteDatabase;

import com.gather.app.util.Rules;

import java.util.List;

/** Statistics of one organization. Every number is counted from the real rows; nothing is estimated. */
public class Insights {
    /** One line of a small chart: a name, a part and a total. */
    public static class Bar {
        public String label;
        public int part, total;
    }

    public int members, newMembers, eventsHeld, attendanceRate, tasksDone, tasksTotal, tasksLate, memories;
    public List<Bar> attendance, committees, contributors;

    public static Insights of(SQLiteDatabase db, String org, long now) {
        Insights s = new Insights();
        s.members = Sql.number(db, "SELECT COUNT(*) FROM memberships WHERE org_id = ? AND status = 'active'", org);
        s.newMembers = Sql.number(db, "SELECT COUNT(*) FROM memberships WHERE org_id = ? AND status = 'active'"
                + " AND joined_at > CAST(? AS INTEGER)", org, String.valueOf(now - 90L * 86400));
        s.eventsHeld = Sql.number(db, "SELECT COUNT(*) FROM events WHERE org_id = ? AND status = 'completed'", org);
        String held = " FROM event_registrations r JOIN events e ON e.id = r.event_id"
                + " WHERE e.org_id = ? AND e.status = 'completed'";
        s.attendanceRate = Rules.percent(Sql.number(db, "SELECT COUNT(*)" + held + " AND r.attended = 1", org),
                Sql.number(db, "SELECT COUNT(*)" + held, org));
        s.tasksTotal = Sql.number(db, "SELECT COUNT(*) FROM tasks WHERE org_id = ?", org);
        s.tasksDone = Sql.number(db, "SELECT COUNT(*) FROM tasks WHERE org_id = ? AND status = 'done'", org);
        s.tasksLate = Sql.number(db, "SELECT COUNT(*) FROM tasks WHERE org_id = ? AND status <> 'done'"
                + " AND due_at < CAST(? AS INTEGER)", org, String.valueOf(now));
        s.memories = Sql.number(db, "SELECT COUNT(*) FROM memory_entries WHERE org_id = ?", org);
        s.attendance = bars(db, "SELECT e.title, COALESCE(SUM(r.attended), 0), COUNT(r.user_id) FROM events e"
                + " LEFT JOIN event_registrations r ON r.event_id = e.id WHERE e.org_id = ? AND e.status = 'completed'"
                + " GROUP BY e.id ORDER BY e.starts_at DESC LIMIT 5", org);
        s.committees = bars(db, "SELECT c.name, COALESCE(SUM(t.status = 'done'), 0), COUNT(t.id) FROM committees c"
                + " LEFT JOIN tasks t ON t.committee_id = c.id WHERE c.org_id = ? GROUP BY c.id ORDER BY c.name", org);
        // Contribution = events attended + tasks finished, compared with everything there was to do.
        s.contributors = bars(db, "SELECT p.full_name, (SELECT COUNT(*) FROM event_registrations r JOIN events e"
                + " ON e.id = r.event_id WHERE e.org_id = m.org_id AND r.user_id = p.id AND r.attended = 1)"
                + " + (SELECT COUNT(*) FROM tasks t WHERE t.org_id = m.org_id AND t.assignee_id = p.id"
                + " AND t.status = 'done') AS score, 0 FROM memberships m JOIN people p ON p.id = m.user_id"
                + " WHERE m.org_id = ? AND m.status = 'active' ORDER BY score DESC, p.full_name LIMIT 5", org);
        return s;
    }

    private static List<Bar> bars(SQLiteDatabase db, String sql, String org) {
        return Sql.list(db, sql, c -> {
            Bar b = new Bar();
            b.label = c.getString(0);
            b.part = c.getInt(1);
            b.total = c.getInt(2);
            return b;
        }, org);
    }
}
