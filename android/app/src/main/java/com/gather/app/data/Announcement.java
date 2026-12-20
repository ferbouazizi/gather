package com.gather.app.data;

import java.util.UUID;

public class Announcement {
    public String id = UUID.randomUUID().toString();
    public String orgId, orgName, authorId, authorName, title = "", body = "";
    public boolean important;
    public int version;
    public long createdAt;
}
