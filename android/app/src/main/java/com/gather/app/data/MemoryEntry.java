package com.gather.app.data;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One entry of Organization Memory, the history that survives each change of team. */
public class MemoryEntry {
    public static final String[] CATEGORIES =
            {"milestone", "achievement", "event", "project", "decision", "leadership", "recruitment", "committee"};

    public String id = UUID.randomUUID().toString();
    public String orgId, title = "", description = "", category = "milestone", eventId, imageId, authorId, authorName;
    /** founded, committee, event or leadership when GATHER wrote the entry itself; otherwise null */
    public String autoKind;
    public long occurredAt;
    public Long attendance, tasksDone;
    public int version;
    public List<Member> people = new ArrayList<>();
}
