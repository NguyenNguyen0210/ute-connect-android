package com.ute.connect.core.model;

import com.google.firebase.Timestamp;

public class UserSession {
    private String sessionId;
    private String deviceName;
    private String platform;
    private Timestamp lastActiveAt;
    private boolean current;

    public UserSession() {}

    public UserSession(String sessionId, String deviceName, String platform,
                       Timestamp lastActiveAt, boolean current) {
        this.sessionId = sessionId;
        this.deviceName = deviceName;
        this.platform = platform;
        this.lastActiveAt = lastActiveAt;
        this.current = current;
    }

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }

    public String getDeviceName() { return deviceName; }
    public void setDeviceName(String deviceName) { this.deviceName = deviceName; }

    public String getPlatform() { return platform; }
    public void setPlatform(String platform) { this.platform = platform; }

    public Timestamp getLastActiveAt() { return lastActiveAt; }
    public void setLastActiveAt(Timestamp lastActiveAt) { this.lastActiveAt = lastActiveAt; }

    public boolean isCurrent() { return current; }
    public void setCurrent(boolean current) { this.current = current; }
}
