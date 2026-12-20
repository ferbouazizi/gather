package com.gather.app.ui;

import android.content.Context;

import com.gather.app.R;
import com.gather.app.data.MemoryEntry;
import com.gather.app.data.Notice;

/** Turns the codes stored in the database into sentences in the user's language. */
public final class Labels {
    private Labels() { }

    public static String role(Context c, String role) {
        return c.getString("admin".equals(role) ? R.string.role_admin
                : "leader".equals(role) ? R.string.role_leader : R.string.role_member);
    }

    public static String priority(Context c, int p) {
        return c.getString(p == 3 ? R.string.priority_high : p == 2 ? R.string.priority_normal : R.string.priority_low);
    }

    public static String status(Context c, String s) {
        return c.getString("done".equals(s) ? R.string.status_done : "doing".equals(s) ? R.string.status_doing : R.string.status_todo);
    }

    public static String visibility(Context c, String v) {
        return c.getString("private".equals(v) ? R.string.vis_private : "hybrid".equals(v) ? R.string.vis_hybrid : R.string.vis_public);
    }

    public static String visibilityHelp(Context c, String v) {
        return c.getString("private".equals(v) ? R.string.vis_private_help
                : "hybrid".equals(v) ? R.string.vis_hybrid_help : R.string.vis_public_help);
    }

    public static String orgCategory(Context c, String code) {
        switch (code) {
            case "tech": return c.getString(R.string.cat_tech);
            case "culture": return c.getString(R.string.cat_culture);
            case "sport": return c.getString(R.string.cat_sport);
            case "social": return c.getString(R.string.cat_social);
            case "business": return c.getString(R.string.cat_business);
            case "science": return c.getString(R.string.cat_science);
            case "education": return c.getString(R.string.cat_education);
            default: return c.getString(R.string.cat_other);
        }
    }

    public static String memoryCategory(Context c, String code) {
        switch (code) {
            case "achievement": return c.getString(R.string.mem_achievement);
            case "event": return c.getString(R.string.event);
            case "project": return c.getString(R.string.mem_project);
            case "decision": return c.getString(R.string.mem_decision);
            case "leadership": return c.getString(R.string.mem_leadership);
            case "recruitment": return c.getString(R.string.mem_recruitment);
            case "committee": return c.getString(R.string.committee);
            default: return c.getString(R.string.mem_milestone);
        }
    }

    public static String resourceCategory(Context c, String code) {
        switch (code) {
            case "template": return c.getString(R.string.res_template);
            case "design": return c.getString(R.string.res_design);
            case "finance": return c.getString(R.string.res_finance);
            case "contact": return c.getString(R.string.res_contact);
            case "other": return c.getString(R.string.cat_other);
            default: return c.getString(R.string.res_document);
        }
    }

    /** Entries written by GATHER store only a name; the sentence is built here. */
    public static String memoryTitle(Context c, MemoryEntry m) {
        if (m.autoKind == null) {
            return m.title;
        }
        switch (m.autoKind) {
            case "founded": return c.getString(R.string.auto_founded, m.title);
            case "committee": return c.getString(R.string.auto_committee, m.title);
            case "leadership": return c.getString(R.string.auto_leadership, m.title);
            default: return m.title;
        }
    }

    public static String memoryResult(Context c, MemoryEntry m) {
        if (m.attendance == null) {
            return "";
        }
        int people = m.attendance.intValue();
        int tasks = m.tasksDone == null ? 0 : m.tasksDone.intValue();
        return c.getResources().getQuantityString(R.plurals.attended, people, people) + " · "
                + c.getResources().getQuantityString(R.plurals.tasks_finished, tasks, tasks);
    }

    public static String notice(Context c, Notice n) {
        switch (n.type) {
            case "request": return c.getString(R.string.n_request, n.actor, n.subject);
            case "joined": return c.getString(R.string.n_joined, n.actor, n.subject);
            case "approved": return c.getString(R.string.n_approved, n.subject);
            case "rejected": return c.getString(R.string.n_rejected, n.subject);
            case "invited": return c.getString(R.string.n_invited, n.actor, n.subject);
            case "removed": return c.getString(R.string.n_removed, n.subject);
            case "role_admin": return c.getString(R.string.n_role, role(c, "admin"), n.subject);
            case "role_leader": return c.getString(R.string.n_role, role(c, "leader"), n.subject);
            case "role_member": return c.getString(R.string.n_role, role(c, "member"), n.subject);
            case "committee_lead": return c.getString(R.string.n_committee_lead, n.subject);
            case "committee_added": return c.getString(R.string.n_committee_added, n.subject);
            case "event_new": return c.getString(R.string.n_event_new, n.subject);
            case "event_organizer": return c.getString(R.string.n_event_organizer, n.subject);
            case "event_changed": return c.getString(R.string.n_event_changed, n.subject);
            case "event_cancelled": return c.getString(R.string.n_event_cancelled, n.subject);
            case "task_assigned": return c.getString(R.string.n_task_assigned, n.actor, n.subject);
            case "task_done": return c.getString(R.string.n_task_done, n.actor, n.subject);
            default: return n.subject;
        }
    }

    public static String operation(Context c, String type) {
        switch (type) {
            case "profile.update": return c.getString(R.string.op_profile);
            case "profile.avatar": return c.getString(R.string.profile_picture);
            case "preferences.update": return c.getString(R.string.preferences);
            case "notification.read": return c.getString(R.string.op_read);
            case "org.save": case "org.new_code": return c.getString(R.string.op_org);
            case "membership.request": return c.getString(R.string.op_request);
            case "membership.leave": return c.getString(R.string.op_leave);
            case "membership.decide": case "membership.respond": return c.getString(R.string.op_answer);
            case "membership.invite": return c.getString(R.string.op_invite);
            case "membership.role": return c.getString(R.string.op_role);
            case "membership.remove": return c.getString(R.string.op_remove);
            case "committee.save": case "committee.delete": case "committee.member": return c.getString(R.string.committee);
            case "event.organizer": return c.getString(R.string.organizers);
            case "event.register": return c.getString(R.string.op_register);
            case "event.attendance": return c.getString(R.string.op_attendance);
            case "event.save": case "event.status": return c.getString(R.string.event);
            case "task.save": case "task.status": case "task.delete": return c.getString(R.string.op_task);
            case "announcement.save": case "announcement.delete": return c.getString(R.string.op_announcement);
            case "memory.save": case "memory.delete": return c.getString(R.string.memory);
            case "image.upload": return c.getString(R.string.picture);
            default: return c.getString(R.string.op_resource);
        }
    }

    /** Error code of the server -> explanation. Unknown codes get a general sentence. */
    public static String error(Context c, String code) {
        switch (code) {
            case "conflict": return c.getString(R.string.err_conflict);
            case "forbidden": return c.getString(R.string.err_forbidden);
            case "missing": return c.getString(R.string.err_missing);
            case "handled": return c.getString(R.string.err_handled);
            case "duplicate": return c.getString(R.string.err_duplicate);
            case "invite_only": return c.getString(R.string.err_invite_only);
            case "bad_code": return c.getString(R.string.err_bad_code);
            case "last_admin": return c.getString(R.string.err_last_admin);
            case "no_account": return c.getString(R.string.err_no_account);
            case "already_member": return c.getString(R.string.err_already_member);
            case "is_leader": return c.getString(R.string.err_is_leader);
            case "event_full": return c.getString(R.string.err_event_full);
            case "event_closed": return c.getString(R.string.err_event_closed);
            case "too_early": return c.getString(R.string.err_too_early);
            case "not_registered": return c.getString(R.string.err_not_registered);
            case "bad_login": return c.getString(R.string.err_bad_login);
            case "bad_current": return c.getString(R.string.err_bad_current);
            case "too_many": return c.getString(R.string.err_too_many);
            case "email_taken": return c.getString(R.string.err_email_taken);
            case "bad_email": return c.getString(R.string.err_email);
            case "weak_password": return c.getString(R.string.password_rule);
            case "bad_url": return c.getString(R.string.err_url);
            case "session": return c.getString(R.string.session_expired);
            default: return c.getString(R.string.err_refused);
        }
    }
}
