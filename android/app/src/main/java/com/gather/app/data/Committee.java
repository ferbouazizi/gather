package com.gather.app.data;

import java.util.UUID;

public class Committee {
    public String id = UUID.randomUUID().toString();
    public String orgId, name = "", description = "", leaderId, leaderName;
    public int memberCount, openTasks, version;

    @Override
    public String toString() { return name; }
}
