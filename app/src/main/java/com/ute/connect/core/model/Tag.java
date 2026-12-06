package com.ute.connect.core.model;

public class Tag {
    private String slug;
    private String code;
    private String title;
    private boolean courseTag;
    private boolean verified;
    private int postCount;

    public Tag() {}

    public Tag(String slug, String code, String title, boolean courseTag, boolean verified, int postCount) {
        this.slug = slug;
        this.code = code;
        this.title = title;
        this.courseTag = courseTag;
        this.verified = verified;
        this.postCount = postCount;
    }

    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public boolean isCourseTag() { return courseTag; }
    public void setCourseTag(boolean courseTag) { this.courseTag = courseTag; }

    public boolean isVerified() { return verified; }
    public void setVerified(boolean verified) { this.verified = verified; }

    public int getPostCount() { return postCount; }
    public void setPostCount(int postCount) { this.postCount = postCount; }
}
