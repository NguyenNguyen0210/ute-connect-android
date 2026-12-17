package com.ute.connect.feature.social.data;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.ute.connect.core.firebase.FirebaseService;
import com.ute.connect.core.model.Community;
import com.ute.connect.core.model.Post;
import com.ute.connect.core.model.Tag;
import com.ute.connect.core.utils.Constants;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TagRepository {
    private final FirebaseFirestore db;

    public TagRepository() {
        db = FirebaseService.getInstance().getFirestore();
    }

    public interface OnTagLoadedListener {
        void onSuccess(Tag tag);
        void onError(Exception e);
    }

    public interface OnTagsListLoadedListener {
        void onSuccess(List<Tag> tags);
        void onError(Exception e);
    }

    public interface OnPostsLoadedListener {
        void onSuccess(List<Post> posts);
        void onError(Exception e);
    }

    public interface OnCommunitiesLoadedListener {
        void onSuccess(List<Community> communities);
        void onError(Exception e);
    }

    // Lấy thông tin chi tiết 1 thẻ từ collection tags/{slug}
    public void getTagBySlug(String tagSlug, OnTagLoadedListener listener) {
        if (tagSlug == null || tagSlug.trim().isEmpty()) {
            if (listener != null) listener.onError(new IllegalArgumentException("Thiếu mã thẻ"));
            return;
        }
        String normalizedSlug = tagSlug.trim().toLowerCase(Locale.ROOT);
        db.collection(Constants.COL_TAGS).document(normalizedSlug)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        Tag tag = doc.toObject(Tag.class);
                        if (tag != null) {
                            if (tag.getSlug() == null || tag.getSlug().isEmpty()) {
                                tag.setSlug(doc.getId());
                            }
                            if (listener != null) listener.onSuccess(tag);
                            return;
                        }
                    }
                    // Fallback cho thẻ tùy chỉnh do người dùng tạo chưa có trong collection tags
                    Tag fallbackTag = new Tag(
                            normalizedSlug,
                            normalizedSlug.toUpperCase(Locale.ROOT),
                            "",
                            false,
                            false,
                            0
                    );
                    if (listener != null) listener.onSuccess(fallbackTag);
                })
                .addOnFailureListener(e -> {
                    if (listener != null) listener.onError(e);
                });
    }

    // Lấy danh sách bài viết gắn thẻ tagSlug (có tùy chọn lọc theo postType: null = tất cả)
    public void getPostsByTag(String tagSlug, String postType, OnPostsLoadedListener listener) {
        if (tagSlug == null || tagSlug.trim().isEmpty()) {
            if (listener != null) listener.onSuccess(new ArrayList<>());
            return;
        }
        String normalizedSlug = tagSlug.trim().toLowerCase(Locale.ROOT);
        Query query = db.collection(Constants.COL_POSTS)
                .whereArrayContains("tags", normalizedSlug);

        if (postType != null && !postType.isEmpty()) {
            query = query.whereEqualTo("postType", postType);
        }

        query.orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .get()
                .addOnSuccessListener(snaps -> {
                    List<Post> posts = new ArrayList<>();
                    if (snaps != null && !snaps.isEmpty()) {
                        posts = snaps.toObjects(Post.class);
                    }
                    if (listener != null) listener.onSuccess(posts);
                })
                .addOnFailureListener(e -> {
                    // Fallback lọc phía client nếu composite index chưa được triển khai trên Firestore
                    db.collection(Constants.COL_POSTS)
                            .orderBy("createdAt", Query.Direction.DESCENDING)
                            .limit(50)
                            .get()
                            .addOnSuccessListener(allSnaps -> {
                                List<Post> filtered = new ArrayList<>();
                                if (allSnaps != null && !allSnaps.isEmpty()) {
                                    for (Post p : allSnaps.toObjects(Post.class)) {
                                        if (hasTag(p, normalizedSlug) && matchesPostType(p, postType)) {
                                            filtered.add(p);
                                        }
                                    }
                                }
                                if (listener != null) listener.onSuccess(filtered);
                            })
                            .addOnFailureListener(err -> {
                                if (listener != null) listener.onError(err);
                            });
                });
    }

    // Lấy tất cả thẻ cho tính năng Tìm kiếm
    public void getAllTags(OnTagsListLoadedListener listener) {
        db.collection(Constants.COL_TAGS)
                .orderBy("postCount", Query.Direction.DESCENDING)
                .limit(50)
                .get()
                .addOnSuccessListener(snaps -> {
                    List<Tag> tags = parseTags(snaps != null ? snaps.getDocuments() : null);
                    if (listener != null) listener.onSuccess(tags);
                })
                .addOnFailureListener(e -> {
                    db.collection(Constants.COL_TAGS)
                            .limit(50)
                            .get()
                            .addOnSuccessListener(snaps -> {
                                List<Tag> tags = parseTags(snaps != null ? snaps.getDocuments() : null);
                                if (listener != null) listener.onSuccess(tags);
                            })
                            .addOnFailureListener(err -> {
                                if (listener != null) listener.onError(err);
                            });
                });
    }

    // Lấy danh sách bài viết gần đây cho tính năng Tìm kiếm
    public void getSearchablePosts(OnPostsLoadedListener listener) {
        db.collection(Constants.COL_POSTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .get()
                .addOnSuccessListener(snaps -> {
                    List<Post> posts = new ArrayList<>();
                    if (snaps != null && !snaps.isEmpty()) {
                        posts = snaps.toObjects(Post.class);
                    }
                    if (listener != null) listener.onSuccess(posts);
                })
                .addOnFailureListener(e -> {
                    if (listener != null) listener.onError(e);
                });
    }

    // Lấy danh sách cộng đồng cho tính năng Tìm kiếm
    public void getSearchableCommunities(OnCommunitiesLoadedListener listener) {
        db.collection(Constants.COL_COMMUNITIES)
                .orderBy("memberCount", Query.Direction.DESCENDING)
                .limit(30)
                .get()
                .addOnSuccessListener(snaps -> {
                    List<Community> communities = new ArrayList<>();
                    if (snaps != null) {
                        for (DocumentSnapshot doc : snaps.getDocuments()) {
                            Community c = doc.toObject(Community.class);
                            if (c != null && c.isActive()) {
                                communities.add(c);
                            }
                        }
                    }
                    if (listener != null) listener.onSuccess(communities);
                })
                .addOnFailureListener(e -> {
                    if (listener != null) listener.onError(e);
                });
    }

    private List<Tag> parseTags(List<DocumentSnapshot> docs) {
        List<Tag> tags = new ArrayList<>();
        if (docs == null) return tags;
        for (DocumentSnapshot doc : docs) {
            Tag tag = doc.toObject(Tag.class);
            if (tag != null) {
                if (tag.getSlug() == null || tag.getSlug().isEmpty()) {
                    tag.setSlug(doc.getId());
                }
                tags.add(tag);
            }
        }
        return tags;
    }

    private boolean hasTag(Post post, String targetSlug) {
        if (post == null || post.getTags() == null) return false;
        for (String t : post.getTags()) {
            if (t != null && t.trim().equalsIgnoreCase(targetSlug)) {
                return true;
            }
        }
        return false;
    }

    private boolean matchesPostType(Post post, String postType) {
        if (postType == null || postType.isEmpty()) return true;
        return post != null && postType.equalsIgnoreCase(post.getPostType());
    }
}
