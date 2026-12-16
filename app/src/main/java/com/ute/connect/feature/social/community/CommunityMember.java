package com.ute.connect.feature.social.community;

import com.google.firebase.Timestamp;

public class CommunityMember {
    private String uid;
    private String displayName;
    private String faculty;
    private Timestamp joinedAt;

    public CommunityMember() {}

    public CommunityMember(String uid, String displayName, String faculty, Timestamp joinedAt) {
        this.uid = uid;
        this.displayName = displayName;
        this.faculty = faculty;
        this.joinedAt = joinedAt;
    }

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }

    public String getFaculty() { return faculty; }
    public void setFaculty(String faculty) { this.faculty = faculty; }

    public Timestamp getJoinedAt() { return joinedAt; }
    public void setJoinedAt(Timestamp joinedAt) { this.joinedAt = joinedAt; }
}
