package com.ute.connect.core.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.Exclude;
import java.util.ArrayList;
import java.util.List;

public class Post {
    private String id;
    private String authorId;
    private String authorName;
    private String communitySlug;
    private String communityName;
    private String postType; // "DISCUSSION" | "QA"
    private String title;
    private String content;
    private List<String> tags;
    private String imageUrl;
    private int upvoteCount; // Net votes (upvotes minus downvotes)
    private Long downvoteCount;
    private int commentCount;
    private Timestamp createdAt;

    public Post() {
        this.tags = new ArrayList<>();
    }

    public Post(String id, String authorId, String authorName, String communitySlug,
                String communityName, String postType, String title, String content,
                List<String> tags, String imageUrl, int upvoteCount, int commentCount,
                Timestamp createdAt) {
        this.id = id;
        this.authorId = authorId;
        this.authorName = authorName;
        this.communitySlug = communitySlug;
        this.communityName = communityName;
        this.postType = postType;
        this.title = title;
        this.content = content;
        this.tags = tags != null ? tags : new ArrayList<>();
        this.imageUrl = imageUrl;
        this.upvoteCount = upvoteCount;
        this.commentCount = commentCount;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getAuthorId() { return authorId; }
    public void setAuthorId(String authorId) { this.authorId = authorId; }

    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }

    public String getCommunitySlug() { return communitySlug; }
    public void setCommunitySlug(String communitySlug) { this.communitySlug = communitySlug; }

    public String getCommunityName() { return communityName; }
    public void setCommunityName(String communityName) { this.communityName = communityName; }

    public String getPostType() { return postType; }
    public void setPostType(String postType) { this.postType = postType; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) { this.tags = tags != null ? tags : new ArrayList<>(); }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    @Exclude
    public Long getDownvoteCount() { return downvoteCount; }
    public void setDownvoteCount(Long count) { downvoteCount = count; }

    public int getUpvoteCount() { return upvoteCount; }
    public void setUpvoteCount(int upvoteCount) { this.upvoteCount = upvoteCount; }

    public int getCommentCount() { return commentCount; }
    public void setCommentCount(int commentCount) { this.commentCount = commentCount; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}
