package com.gather.app.data;

/** A person seen through one organization: the role belongs to the membership, not to the person. */
public class Member {
    public String userId, orgId, name, email = "", university = "", bio = "", roleId, status;
    /** Id of the profile picture, or null. */
    public String avatarId;
    public Long joinedAt;
    public long createdAt;
    public int version;

    @Override
    public String toString() { return name; } // text shown by drop-down lists
}
