package com.gather.app.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import com.gather.app.sync.SyncManager;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Everything the user can change. Each action does the same two things in ONE SQLite transaction:
 * 1. change the local tables, so that the screen is right immediately, even without network;
 * 2. add the action to sync_queue, so that the server receives it later.
 * Call these methods from a background thread (Async.run).
 */
public class Actions {
    private final Context context;
    private final String me;

    public Actions(Context c) {
        context = c.getApplicationContext();
        me = new Session(c).userId();
    }

    private void commit(String type, JSONObject payload, String subject, Consumer<SQLiteDatabase> localChange) {
        SQLiteDatabase db = GatherDb.get(context).getWritableDatabase();
        db.beginTransaction();
        try {
            localChange.accept(db);
            SyncQueue.add(db, type, payload, subject);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        SyncManager.get(context).localChange();
    }

    /** json("id", x, "title", y...). A null value is simply absent. */
    private static JSONObject json(Object... pairs) {
        try {
            JSONObject o = new JSONObject();
            for (int i = 0; i < pairs.length; i += 2) {
                o.put((String) pairs[i], pairs[i + 1]);
            }
            return o;
        } catch (JSONException e) {
            throw new IllegalArgumentException(e);
        }
    }

    /** Same idea for a row of SQLite. */
    private static ContentValues values(Object... pairs) {
        ContentValues v = new ContentValues();
        for (int i = 0; i < pairs.length; i += 2) {
            Object value = pairs[i + 1];
            v.put((String) pairs[i], value == null ? null : value instanceof Boolean
                    ? ((Boolean) value ? "1" : "0") : value.toString());
        }
        return v;
    }

    private static long now() { return System.currentTimeMillis() / 1000; }

    private static void insert(SQLiteDatabase db, String table, ContentValues v) {
        db.insertWithOnConflict(table, null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    /** New row, or edited row with version + 1. */
    private static void save(SQLiteDatabase db, String table, String id, int version, ContentValues v) {
        v.put("version", version + 1);
        if (version == 0) {
            v.put("id", id);
            v.put("created_at", now());
            insert(db, table, v);
        } else {
            db.update(table, v, "id = ?", new String[]{id});
        }
    }

    private static void delete(SQLiteDatabase db, String table, String id) {
        db.delete(table, "id = ?", new String[]{id});
    }

    // ---- Account -------------------------------------------------------------------

    public void saveProfile(Member m) {
        commit("profile.update", json("id", me, "full_name", m.name, "university", m.university, "bio", m.bio,
                "base_version", m.version), m.name, db -> save(db, "people", me, m.version,
                values("full_name", m.name, "university", m.university, "bio", m.bio)));
    }

    /** My own profile picture. null = back to the initials. The file is already on the phone (see Images). */
    public void setAvatar(String imageId) {
        if (imageId != null) {
            uploadImage(imageId, null);
        }
        commit("profile.avatar", json("avatar_id", imageId), "", db -> db.execSQL(
                "UPDATE people SET avatar_id = ? WHERE id = ?", new Object[]{imageId, me}));
    }

    public void savePreferences(Preferences p) {
        commit("preferences.update", json("notify_tasks", p.tasks ? 1 : 0, "notify_events", p.events ? 1 : 0,
                "notify_announcements", p.announcements ? 1 : 0, "reminder_hours", p.reminderHours), "",
                db -> insert(db, "preferences", values("user_id", me, "notify_tasks", p.tasks, "notify_events", p.events,
                        "notify_announcements", p.announcements, "reminder_hours", p.reminderHours)));
    }

    /** null = all notifications. */
    public void readNotice(String id) {
        commit("notification.read", json("id", id), "", db -> db.execSQL(
                "UPDATE notifications SET is_read = 1" + (id == null ? "" : " WHERE id = ?"),
                id == null ? new Object[0] : new Object[]{id}));
    }

    // ---- Organizations and members ----------------------------------------------------

    public void saveOrganization(Organization o) {
        commit("org.save", json("id", o.id, "name", o.name, "tagline", o.tagline, "description", o.description,
                "category", o.category, "university", o.university, "visibility", o.visibility, "base_version", o.version), o.name, db -> {
            save(db, "organizations", o.id, o.version, values("name", o.name, "tagline", o.tagline,
                    "description", o.description, "category", o.category,
                    "university", o.university, "visibility", o.visibility));
            if (o.version == 0) {
                db.execSQL("UPDATE organizations SET member_count = 1 WHERE id = ?", new Object[]{o.id});
                setMembership(db, o.id, me, "admin", "active");
            }
        });
    }

    private static void setMembership(SQLiteDatabase db, String org, String user, String role, String status) {
        insert(db, "memberships", values("id", UUID.randomUUID(), "org_id", org, "user_id", user, "role_id", role,
                "status", status, "joined_at", "active".equals(status) ? now() : null, "created_at", now()));
    }

    private static void setStatus(SQLiteDatabase db, String org, String user, String status) {
        db.execSQL("UPDATE memberships SET status = ?, joined_at = ? WHERE org_id = ? AND user_id = ?",
                new Object[]{status, "active".equals(status) ? now() : null, org, user});
    }

    public void newInviteCode(Organization o) {
        commit("org.new_code", json("org_id", o.id), o.name, db -> db.execSQL(
                "UPDATE organizations SET invite_code = NULL WHERE id = ?", new Object[]{o.id}));
    }

    public void requestMembership(Organization o) {
        commit("membership.request", json("org_id", o.id), o.name,
                db -> setMembership(db, o.id, me, "member", "pending"));
    }

    public void answerInvitation(Organization o, boolean accept) {
        commit("membership.respond", json("org_id", o.id, "accept", accept ? 1 : 0), o.name,
                db -> setStatus(db, o.id, me, accept ? "active" : "rejected"));
    }

    /** Also cancels my own pending request. */
    public void leave(Organization o) {
        commit("membership.leave", json("org_id", o.id), o.name,
                db -> setStatus(db, o.id, me, o.isMine() ? "left" : "rejected"));
    }

    public void decideRequest(Member m, boolean approve) {
        commit("membership.decide", json("org_id", m.orgId, "user_id", m.userId, "approve", approve ? 1 : 0), m.name,
                db -> setStatus(db, m.orgId, m.userId, approve ? "active" : "rejected"));
    }

    /** The phone does not know who owns this e-mail: the invitation appears after the synchronization. */
    public void invite(String orgId, String email) {
        commit("membership.invite", json("org_id", orgId, "email", email), email, db -> { });
    }

    public void setRole(Member m, String role) {
        commit("membership.role", json("org_id", m.orgId, "user_id", m.userId, "role_id", role), m.name,
                db -> db.execSQL("UPDATE memberships SET role_id = ? WHERE org_id = ? AND user_id = ?",
                        new Object[]{role, m.orgId, m.userId}));
    }

    /** Removes a member, or cancels an invitation. */
    public void removeMember(Member m) {
        commit("membership.remove", json("org_id", m.orgId, "user_id", m.userId), m.name,
                db -> setStatus(db, m.orgId, m.userId, "active".equals(m.status) ? "left" : "rejected"));
    }

    public void saveCommittee(Committee c) {
        commit("committee.save", json("id", c.id, "org_id", c.orgId, "name", c.name, "description", c.description,
                "leader_id", c.leaderId, "base_version", c.version), c.name, db -> {
            save(db, "committees", c.id, c.version, values("org_id", c.orgId, "name", c.name,
                    "description", c.description, "leader_id", c.leaderId));
            if (c.leaderId != null) {
                insert(db, "committee_members", values("committee_id", c.id, "user_id", c.leaderId));
                db.execSQL("UPDATE memberships SET role_id = 'leader' WHERE org_id = ? AND user_id = ?"
                        + " AND role_id = 'member'", new Object[]{c.orgId, c.leaderId});
            }
        });
    }

    public void deleteCommittee(Committee c) {
        commit("committee.delete", json("id", c.id), c.name, db -> {
            delete(db, "committees", c.id);
            db.execSQL("UPDATE tasks SET committee_id = NULL WHERE committee_id = ?", new Object[]{c.id});
        });
    }

    public void setCommitteeMember(Committee c, Member m, boolean member) {
        commit("committee.member", json("committee_id", c.id, "user_id", m.userId, "member", member ? 1 : 0),
                m.name + " · " + c.name, db -> {
            if (member) {
                insert(db, "committee_members", values("committee_id", c.id, "user_id", m.userId));
            } else {
                db.delete("committee_members", "committee_id = ? AND user_id = ?", new String[]{c.id, m.userId});
            }
        });
    }

    // ---- Events ------------------------------------------------------------------------

    public void saveEvent(Event e) {
        commit("event.save", json("id", e.id, "org_id", e.orgId, "title", e.title, "description", e.description,
                "location", e.location, "latitude", e.latitude, "longitude", e.longitude, "starts_at", e.startsAt,
                "ends_at", e.endsAt, "capacity", e.capacity, "image_id", e.imageId, "open_to_all", e.openToAll ? 1 : 0,
                "base_version", e.version), e.title,
                db -> {
            ContentValues v = values("org_id", e.orgId, "title", e.title, "description", e.description,
                    "location", e.location, "latitude", e.latitude, "longitude", e.longitude, "starts_at", e.startsAt,
                    "ends_at", e.endsAt, "capacity", e.capacity, "image_id", e.imageId, "open_to_all", e.openToAll);
            if (e.version == 0) {
                v.put("status", "planned");
                insert(db, "event_organizers", values("event_id", e.id, "user_id", me)); // as on the server
            }
            save(db, "events", e.id, e.version, v);
        });
    }

    public void setEventStatus(Event e, String status) {
        commit("event.status", json("id", e.id, "status", status), e.title, db -> db.execSQL(
                "UPDATE events SET status = ? WHERE id = ?", new Object[]{status, e.id}));
    }

    public void setOrganizer(Event e, Member m, boolean organizer) {
        commit("event.organizer", json("event_id", e.id, "user_id", m.userId, "organizer", organizer ? 1 : 0),
                m.name + " · " + e.title, db -> {
            if (organizer) {
                insert(db, "event_organizers", values("event_id", e.id, "user_id", m.userId));
            } else {
                db.delete("event_organizers", "event_id = ? AND user_id = ?", new String[]{e.id, m.userId});
            }
        });
    }

    public void register(Event e, boolean registered) {
        commit("event.register", json("event_id", e.id, "registered", registered ? 1 : 0), e.title, db -> {
            if (registered) {
                insert(db, "event_registrations", values("event_id", e.id, "user_id", me, "registered_at", now(),
                        "attended", 0));
            } else {
                db.delete("event_registrations", "event_id = ? AND user_id = ?", new String[]{e.id, me});
            }
        });
    }

    public void setAttendance(Event e, Member m, boolean attended) {
        commit("event.attendance", json("event_id", e.id, "user_id", m.userId, "attended", attended ? 1 : 0),
                m.name + " · " + e.title, db -> db.execSQL(
                        "UPDATE event_registrations SET attended = ? WHERE event_id = ? AND user_id = ?",
                        new Object[]{attended ? 1 : 0, e.id, m.userId}));
    }

    // ---- Tasks ----------------------------------------------------------------------------

    public void saveTask(Task t) {
        commit("task.save", json("id", t.id, "org_id", t.orgId, "committee_id", t.committeeId, "event_id", t.eventId,
                "title", t.title, "description", t.description, "assignee_id", t.assigneeId, "priority", t.priority,
                "due_at", t.dueAt, "base_version", t.version), t.title, db -> {
            ContentValues v = values("org_id", t.orgId, "committee_id", t.committeeId, "event_id", t.eventId,
                    "title", t.title, "description", t.description, "assignee_id", t.assigneeId,
                    "priority", t.priority, "due_at", t.dueAt);
            if (t.version == 0) {
                v.put("status", "todo");
                v.put("created_by", me);
            }
            save(db, "tasks", t.id, t.version, v);
        });
    }

    public void setTaskStatus(Task t, String status) {
        commit("task.status", json("id", t.id, "status", status), t.title, db -> db.execSQL(
                "UPDATE tasks SET status = ? WHERE id = ?", new Object[]{status, t.id}));
    }

    public void deleteTask(Task t) {
        commit("task.delete", json("id", t.id), t.title, db -> delete(db, "tasks", t.id));
    }

    // ---- Announcements, memory, resources ---------------------------------------------------

    public void saveAnnouncement(Announcement a) {
        commit("announcement.save", json("id", a.id, "org_id", a.orgId, "title", a.title, "body", a.body,
                "important", a.important ? 1 : 0, "base_version", a.version), a.title, db -> {
            ContentValues v = values("org_id", a.orgId, "title", a.title, "body", a.body, "important", a.important);
            if (a.version == 0) {
                v.put("author_id", me);
            }
            save(db, "announcements", a.id, a.version, v);
        });
    }

    public void deleteAnnouncement(Announcement a) {
        commit("announcement.delete", json("id", a.id), a.title, db -> delete(db, "announcements", a.id));
    }

    public void saveMemory(MemoryEntry m, List<String> people) {
        commit("memory.save", json("id", m.id, "org_id", m.orgId, "title", m.title, "description", m.description,
                "category", m.category, "occurred_at", m.occurredAt, "event_id", m.eventId, "image_id", m.imageId,
                "people", new JSONArray(people), "base_version", m.version), m.title, db -> {
            ContentValues v = values("org_id", m.orgId, "title", m.title, "description", m.description,
                    "category", m.category, "occurred_at", m.occurredAt, "event_id", m.eventId, "image_id", m.imageId);
            if (m.version == 0) {
                v.put("author_id", me);
            }
            save(db, "memory_entries", m.id, m.version, v);
            db.delete("memory_people", "entry_id = ?", new String[]{m.id});
            for (String user : people) {
                insert(db, "memory_people", values("entry_id", m.id, "user_id", user));
            }
        });
    }

    public void deleteMemory(MemoryEntry m) {
        commit("memory.delete", json("id", m.id), m.title, db -> delete(db, "memory_entries", m.id));
    }

    public void saveResource(Resource r) {
        commit("resource.save", json("id", r.id, "org_id", r.orgId, "title", r.title, "url", r.url,
                "description", r.description, "category", r.category, "base_version", r.version), r.title, db -> {
            ContentValues v = values("org_id", r.orgId, "title", r.title, "url", r.url, "description", r.description,
                    "category", r.category);
            if (r.version == 0) {
                v.put("added_by", me);
            }
            save(db, "resources", r.id, r.version, v);
        });
    }

    public void deleteResource(Resource r) {
        commit("resource.delete", json("id", r.id), r.title, db -> delete(db, "resources", r.id));
    }

    /** The picture is already in the app's private folder (see Images); it is sent before the item that shows it.
     * orgId null = a profile picture. */
    public void uploadImage(String imageId, String orgId) {
        commit("image.upload", json("id", imageId, "org_id", orgId), "", db -> { });
    }
}
