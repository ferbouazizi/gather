package com.gather.app.data;

import java.util.UUID;

public class Task {
    public String id = UUID.randomUUID().toString();
    public String orgId, orgName, committeeId, committeeName, eventId, eventTitle, title = "", description = "";
    public String assigneeId, assigneeName, status = "todo", createdBy;
    public int priority = 2, version;
    public Long dueAt;
    public long createdAt;

    public boolean isDone() { return "done".equals(status); }

    /** Still to do, and its deadline (if any) has not passed. Every task is exactly one of: current, late, done. */
    public boolean isCurrent(long now) { return !isDone() && !isLate(now); }

    public boolean isLate(long now) { return !isDone() && dueAt != null && dueAt < now; }
}
