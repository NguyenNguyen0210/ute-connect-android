package com.ute.connect.core.model;

import com.google.firebase.Timestamp;

public class NotificationItem {
    private String id;
    private String type; // "COMMENT" | "UPVOTE" | "REPLY" | "COMMUNITY"
    private String message;
    private String targetPostId;
    private boolean read;
    private Timestamp createdAt;

    public NotificationItem() {}

    public NotificationItem(String id, String type, String message, String targetPostId,
                            boolean read, Timestamp createdAt) {
        this.id = id;
        this.type = type;
        this.message = message;
        this.targetPostId = targetPostId;
        this.read = read;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getTargetPostId() { return targetPostId; }
    public void setTargetPostId(String targetPostId) { this.targetPostId = targetPostId; }

    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}
