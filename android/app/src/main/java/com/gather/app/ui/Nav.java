package com.gather.app.ui;

import android.content.Context;
import android.content.Intent;

import com.gather.app.data.Notice;

/** All explicit Intents of the app in one place. A screen receives the id of what it must show as an extra. */
public final class Nav {
    public static final String ID = "id", ORG = "org", SECTION = "section", EVENT = "event", COMMITTEE = "committee";

    private Nav() { }

    private static Intent to(Context c, Class<?> screen, String id) {
        return new Intent(c, screen).putExtra(ID, id);
    }

    public static Intent section(Context c, Section s, String orgId) {
        return new Intent(c, SectionActivity.class).putExtra(SECTION, s.name()).putExtra(ORG, orgId);
    }

    public static Intent org(Context c, String id) { return to(c, OrgActivity.class, id); }

    public static Intent preview(Context c, String id) { return to(c, OrgPreviewActivity.class, id); }

    public static Intent event(Context c, String id) { return to(c, EventActivity.class, id); }

    public static Intent task(Context c, String id) { return to(c, TaskActivity.class, id); }

    public static Intent announcement(Context c, String id) { return to(c, AnnouncementActivity.class, id); }

    public static Intent memory(Context c, String id) { return to(c, MemoryEntryActivity.class, id); }

    public static Intent committee(Context c, String id) { return to(c, CommitteeActivity.class, id); }

    /** id null = create a new item in this organization. */
    public static Intent edit(Context c, Class<?> screen, String orgId, String id) {
        return to(c, screen, id).putExtra(ORG, orgId);
    }

    /** Where a notification leads. */
    public static Intent forNotice(Context c, Notice n) {
        switch (n.type) {
            case "invited": return preview(c, n.orgId);
            case "request": return section(c, Section.MEMBERS, n.orgId);
            case "task_assigned": case "task_done":
                return n.targetId == null ? section(c, Section.TASKS, n.orgId) : task(c, n.targetId);
            case "event_new": case "event_organizer": case "event_changed": case "event_cancelled":
                return n.targetId == null ? section(c, Section.EVENTS, n.orgId) : event(c, n.targetId);
            case "announcement":
                return n.targetId == null ? section(c, Section.ANNOUNCEMENTS, n.orgId) : announcement(c, n.targetId);
            case "removed": case "rejected": return new Intent(c, HomeActivity.class);
            default: return n.orgId == null ? new Intent(c, HomeActivity.class) : org(c, n.orgId);
        }
    }
}
