package com.gather.app.data;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.List;

public final class TableOrganizations {
    private static final String SELECT = "SELECT o.*, m.status AS my_status, m.role_id AS my_role"
            + " FROM organizations o LEFT JOIN memberships m ON m.org_id = o.id AND m.user_id = ? ";

    private TableOrganizations() { }

    private static Organization read(Cursor c) {
        Organization o = new Organization();
        o.id = Sql.text(c, "id");
        o.name = Sql.text(c, "name");
        o.tagline = Sql.text(c, "tagline");
        o.description = Sql.text(c, "description");
        o.category = Sql.text(c, "category");
        o.university = Sql.text(c, "university") == null ? "" : Sql.text(c, "university");
        o.visibility = Sql.text(c, "visibility");
        o.inviteCode = Sql.text(c, "invite_code");
        o.memberCount = Sql.integer(c, "member_count");
        o.version = Sql.integer(c, "version");
        o.createdAt = Sql.num(c, "created_at");
        o.myStatus = Sql.text(c, "my_status");
        o.myRole = Sql.text(c, "my_role");
        return o;
    }

    public static List<Organization> mine(SQLiteDatabase db, String me) {
        return Sql.list(db, SELECT + "WHERE m.status = 'active' ORDER BY o.name COLLATE NOCASE",
                TableOrganizations::read, me);
    }

    /** Invitations received and requests sent. */
    public static List<Organization> waiting(SQLiteDatabase db, String me) {
        return Sql.list(db, SELECT + "WHERE m.status IN ('invited','pending') ORDER BY m.status",
                TableOrganizations::read, me);
    }

    public static List<Organization> discoverable(SQLiteDatabase db, String me) {
        return Sql.list(db, SELECT + "WHERE o.visibility <> 'private' AND (m.status IS NULL OR m.status <> 'active')"
                + " ORDER BY o.name COLLATE NOCASE", TableOrganizations::read, me);
    }

    public static Organization find(SQLiteDatabase db, String me, String id) {
        return Sql.first(db, SELECT + "WHERE o.id = ?", TableOrganizations::read, me, id);
    }

    /** Does my role in THIS organization hold the permission? The server checks again anyway. */
    public static boolean can(SQLiteDatabase db, String me, String orgId, String permission) {
        return Sql.number(db, "SELECT COUNT(*) FROM memberships m JOIN role_permissions p ON p.role_id = m.role_id"
                + " WHERE m.org_id = ? AND m.user_id = ? AND m.status = 'active' AND p.permission_id = ?",
                orgId, me, permission) > 0;
    }
}
