package com.gather.app.data;

import java.util.UUID;

public class Resource {
    public static final String[] CATEGORIES = {"document", "template", "design", "finance", "contact", "other"};

    public String id = UUID.randomUUID().toString();
    public String orgId, title = "", url = "", description = "", category = "document", addedBy, addedByName;
    public int version;
    public long createdAt;
}
