package com.gather.app.data;

/** A line of the notification centre. The sentence is built by the app, in the user's language. */
public class Notice {
    public String id, orgId, orgName, type, actor, subject, targetId;
    public boolean read;
    public long createdAt;
}
