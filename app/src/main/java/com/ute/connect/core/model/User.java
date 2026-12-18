package com.ute.connect.core.model;

import com.google.firebase.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class User {
    private String uid;
    private String displayName;
    private String email;
    private String avatarUrl;
    private String bio;
    private String faculty;
    private List<String> joinedCommunities;
    private boolean onboardingCompleted;
    private boolean emailVerified;
    private boolean demoOtpVerified;
    private int postCount;
    private int commentCount;
    private Timestamp createdAt;

    public User() {
        this.joinedCommunities = new ArrayList<>();
    }

    public User(String uid, String displayName, String email) {
        this.uid = uid;
        this.displayName = displayName;
        this.email = email;
        this.avatarUrl = "";
        this.bio = "";
        this.faculty = "";
        this.joinedCommunities = new ArrayList<>();
        this.onboardingCompleted = false;
        this.emailVerified = false;
        this.demoOtpVerified = false;
        this.postCount = 0;
        this.commentCount = 0;
        this.createdAt = Timestamp.now();
    }

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }

    public String getFaculty() { return faculty; }
    public void setFaculty(String faculty) { this.faculty = faculty; }

    public List<String> getJoinedCommunities() { return joinedCommunities; }
    public void setJoinedCommunities(List<String> joinedCommunities) {
        this.joinedCommunities = joinedCommunities != null ? joinedCommunities : new ArrayList<>();
    }

    public boolean isOnboardingCompleted() { return onboardingCompleted; }
    public void setOnboardingCompleted(boolean onboardingCompleted) { this.onboardingCompleted = onboardingCompleted; }

    public boolean isEmailVerified() { return emailVerified; }
    public void setEmailVerified(boolean emailVerified) { this.emailVerified = emailVerified; }

    public boolean isDemoOtpVerified() { return demoOtpVerified; }
    public void setDemoOtpVerified(boolean demoOtpVerified) { this.demoOtpVerified = demoOtpVerified; }

    public boolean hasCompletedVerification(boolean firebaseEmailVerified) {
        return firebaseEmailVerified || emailVerified || demoOtpVerified;
    }

    public int getPostCount() { return postCount; }
    public void setPostCount(int postCount) { this.postCount = postCount; }

    public int getCommentCount() { return commentCount; }
    public void setCommentCount(int commentCount) { this.commentCount = commentCount; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}
