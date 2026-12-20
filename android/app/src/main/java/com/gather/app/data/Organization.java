package com.gather.app.data;

import java.util.UUID;

/** One row of "organizations", plus the connected user's own place in it. Models are simple data holders. */
public class Organization {
    public String id = UUID.randomUUID().toString();
    public String name = "", tagline = "", description = "", category = "other", university = "", visibility = "public";
    public String inviteCode;
    public int memberCount, version;
    public long createdAt;
    /** null when the user has no link with the organization */
    public String myStatus, myRole;

    public boolean isMine() { return "active".equals(myStatus); }
}
