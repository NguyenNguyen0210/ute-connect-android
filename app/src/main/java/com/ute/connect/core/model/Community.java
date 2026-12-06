package com.ute.connect.core.model;

public class Community {
    private String slug;
    private String name;
    private String iconEmoji;
    private String description;
    private int memberCount;
    private int postCount;
    private boolean active;

    public Community() {}

    public Community(String slug, String name, String iconEmoji, String description,
                     int memberCount, int postCount, boolean active) {
        this.slug = slug;
        this.name = name;
        this.iconEmoji = iconEmoji;
        this.description = description;
        this.memberCount = memberCount;
        this.postCount = postCount;
        this.active = active;
    }

    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getIconEmoji() { return iconEmoji; }
    public void setIconEmoji(String iconEmoji) { this.iconEmoji = iconEmoji; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public int getMemberCount() { return memberCount; }
    public void setMemberCount(int memberCount) { this.memberCount = memberCount; }

    public int getPostCount() { return postCount; }
    public void setPostCount(int postCount) { this.postCount = postCount; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
