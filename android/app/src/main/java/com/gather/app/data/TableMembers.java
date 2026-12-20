package com.gather.app.data;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.List;

public final class TableMembers {
    private static final String SELECT = "SELECT p.*, m.org_id, m.role_id, m.status, m.joined_at, m.created_at"
            + " FROM memberships m JOIN people p ON p.id = m.user_id ";

    private TableMembers() { }

    private static Member read(Cursor c) {
        Member m = new Member();
        m.userId = Sql.text(c, "id");
        m.orgId = Sql.text(c, "org_id");
        m.name = Sql.text(c, "full_name");
        m.email = Sql.text(c, "email");
        m.university = Sql.text(c, "university");
        m.bio = Sql.text(c, "bio");
        m.avatarId = Sql.text(c, "avatar_id");
        m.version = Sql.integer(c, "version");
        m.roleId = Sql.text(c, "role_id");
        m.status = Sql.text(c, "status");
        m.joinedAt = Sql.numOrNull(c, "joined_at");
        m.createdAt = Sql.num(c, "created_at");
        return m;
    }

    /** Active members, requests, invitations and former members; the screen filters them. */
    public static List<Member> all(SQLiteDatabase db, String orgId) {
        return Sql.list(db, SELECT + "WHERE m.org_id = ? ORDER BY p.full_name COLLATE NOCASE", TableMembers::read, orgId);
    }

    public static List<Member> active(SQLiteDatabase db, String orgId) {
        return Sql.list(db, SELECT + "WHERE m.org_id = ? AND m.status = 'active' ORDER BY p.full_name COLLATE NOCASE",
                TableMembers::read, orgId);
    }

    public static List<Member> ofCommittee(SQLiteDatabase db, String committeeId) {
        return Sql.list(db, SELECT + "JOIN committee_members k ON k.user_id = m.user_id"
                + " JOIN committees c ON c.id = k.committee_id AND c.org_id = m.org_id"
                + " WHERE c.id = ? ORDER BY p.full_name COLLATE NOCASE", TableMembers::read, committeeId);
    }

    /** Requests to join, in all organizations where I manage members. */
    public static List<Member> requestsForMe(SQLiteDatabase db, String me) {
        return Sql.list(db, SELECT + "WHERE m.status = 'pending' AND m.user_id <> ? ORDER BY m.created_at",
                TableMembers::read, me);
    }

    private static Member readPerson(Cursor c) {
        Member m = new Member();
        m.userId = Sql.text(c, "id");
        m.name = Sql.text(c, "full_name");
        m.email = Sql.text(c, "email");
        m.university = Sql.text(c, "university");
        m.bio = Sql.text(c, "bio");
        m.avatarId = Sql.text(c, "avatar_id");
        m.version = Sql.integer(c, "version");
        return m;
    }

    public static Member person(SQLiteDatabase db, String userId) {
        return Sql.first(db, "SELECT * FROM people WHERE id = ?", TableMembers::readPerson, userId);
    }

    /** Participants of an event; "status" says whether they attended. */
    public static List<Member> participants(SQLiteDatabase db, String eventId) {
        return Sql.list(db, "SELECT p.*, r.attended FROM event_registrations r JOIN people p ON p.id = r.user_id"
                + " WHERE r.event_id = ? ORDER BY p.full_name COLLATE NOCASE", c -> {
            Member m = readPerson(c);
            m.status = Sql.flag(c, "attended") ? "attended" : "registered";
            return m;
        }, eventId);
    }

    public static List<Member> organizers(SQLiteDatabase db, String eventId) {
        return Sql.list(db, "SELECT p.* FROM event_organizers o JOIN people p ON p.id = o.user_id WHERE o.event_id = ?"
                + " ORDER BY p.full_name COLLATE NOCASE", TableMembers::readPerson, eventId);
    }

    public static List<Member> ofMemory(SQLiteDatabase db, String entryId) {
        return Sql.list(db, "SELECT p.* FROM memory_people e JOIN people p ON p.id = e.user_id WHERE e.entry_id = ?"
                + " ORDER BY p.full_name COLLATE NOCASE", TableMembers::readPerson, entryId);
    }
}
