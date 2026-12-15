package com.ute.connect.feature.social.data;

import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.ute.connect.core.firebase.FirebaseService;
import com.ute.connect.core.model.Comment;
import com.ute.connect.core.model.Post;
import com.ute.connect.core.utils.Constants;

import java.util.ArrayList;
import java.util.List;

public class PostRepository {
    private final FirebaseFirestore db;

    public PostRepository() {
        db = FirebaseService.getInstance().getFirestore();
    }

    public interface OnPostLoadedListener {
        void onSuccess(List<Post> posts);
        void onError(Exception e);
    }

    public interface OnSinglePostLoadedListener {
        void onSuccess(Post post);
        void onError(Exception e);
    }

    public interface OnCommentsLoadedListener {
        void onSuccess(List<Comment> comments);
        void onError(Exception e);
    }

    public interface OnCommentAddedListener {
        void onSuccess();
        void onError(Exception e);
    }

    public interface OnActionResultListener {
        void onSuccess();
        void onError(Exception e);
    }

    // Lấy bài viết mới nhất
    public void getLatestPosts(OnPostLoadedListener listener) {
        db.collection(Constants.COL_POSTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<Post> posts = new ArrayList<>();
                    if (!queryDocumentSnapshots.isEmpty()) {
                        posts = queryDocumentSnapshots.toObjects(Post.class);
                    }
                    listener.onSuccess(posts);
                })
                .addOnFailureListener(listener::onError);
    }

    // Lấy bài viết "Dành cho bạn" (Top upvote + phổ biến)
    public void getForYouPosts(OnPostLoadedListener listener) {
        db.collection(Constants.COL_POSTS)
                .orderBy("upvoteCount", Query.Direction.DESCENDING)
                .limit(20)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<Post> posts = new ArrayList<>();
                    if (!queryDocumentSnapshots.isEmpty()) {
                        posts = queryDocumentSnapshots.toObjects(Post.class);
                    }
                    listener.onSuccess(posts);
                })
                .addOnFailureListener(listener::onError);
    }

    // Lấy bài viết "Đang theo dõi" (Các cộng đồng chính)
    public void getFollowingPosts(OnPostLoadedListener listener) {
        db.collection(Constants.COL_POSTS)
                .whereIn("communitySlug", java.util.Arrays.asList("ute-cntt", "goc-hoc-tap"))
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<Post> posts = new ArrayList<>();
                    if (!queryDocumentSnapshots.isEmpty()) {
                        posts = queryDocumentSnapshots.toObjects(Post.class);
                    }
                    listener.onSuccess(posts);
                })
                .addOnFailureListener(e -> {
                    // Fallback to latest posts if index missing or error
                    getLatestPosts(listener);
                });
    }

    // Lấy 1 bài viết theo ID
    public void getPostById(String postId, OnSinglePostLoadedListener listener) {
        db.collection(Constants.COL_POSTS).document(postId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Post post = documentSnapshot.toObject(Post.class);
                        listener.onSuccess(post);
                    } else {
                        listener.onError(new Exception("Không tìm thấy bài viết"));
                    }
                })
                .addOnFailureListener(listener::onError);
    }

    // Lấy danh sách bình luận của bài viết
    public void getCommentsForPost(String postId, OnCommentsLoadedListener listener) {
        db.collection(Constants.COL_POSTS).document(postId)
                .collection(Constants.SUB_COMMENTS)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<Comment> comments = new ArrayList<>();
                    if (!queryDocumentSnapshots.isEmpty()) {
                        comments = queryDocumentSnapshots.toObjects(Comment.class);
                    }
                    listener.onSuccess(comments);
                })
                .addOnFailureListener(listener::onError);
    }

    // Thêm bình luận mới vào bài viết
    public void addComment(String postId, Comment comment, OnCommentAddedListener listener) {
        String cmtId = comment.getId() != null && !comment.getId().isEmpty()
                ? comment.getId()
                : db.collection(Constants.COL_POSTS).document(postId).collection(Constants.SUB_COMMENTS).document().getId();
        comment.setId(cmtId);

        db.collection(Constants.COL_POSTS).document(postId)
                .collection(Constants.SUB_COMMENTS).document(cmtId)
                .set(comment)
                .addOnSuccessListener(unused -> {
                    // Tăng commentCount của bài viết
                    db.collection(Constants.COL_POSTS).document(postId)
                            .update("commentCount", FieldValue.increment(1));
                    listener.onSuccess();
                })
                .addOnFailureListener(listener::onError);
    }

    // Upvote bài viết với Transaction (posts/{postId}/votes/{uid})
    public void upvotePost(String postId, String uid, OnActionResultListener listener) {
        if (postId == null || uid == null) return;
        db.runTransaction(transaction -> {
            var voteDocRef = db.collection(Constants.COL_POSTS).document(postId)
                    .collection("votes").document(uid);
            var postDocRef = db.collection(Constants.COL_POSTS).document(postId);

            var voteSnap = transaction.get(voteDocRef);
            var postSnap = transaction.get(postDocRef);

            long currentUpvotes = postSnap.exists() && postSnap.contains("upvoteCount")
                    ? postSnap.getLong("upvoteCount") : 0;

            if (voteSnap.exists() && Integer.valueOf(1).equals(voteSnap.get("voteType", Integer.class))) {
                // Đã upvote -> Hủy upvote
                transaction.delete(voteDocRef);
                transaction.update(postDocRef, "upvoteCount", Math.max(0, currentUpvotes - 1));
            } else {
                // Chưa upvote -> Upvote +1
                java.util.Map<String, Object> voteData = new java.util.HashMap<>();
                voteData.put("voteType", 1);
                voteData.put("votedAt", com.google.firebase.Timestamp.now());
                transaction.set(voteDocRef, voteData);
                transaction.update(postDocRef, "upvoteCount", currentUpvotes + 1);
            }
            return null;
        }).addOnSuccessListener(unused -> {
            if (listener != null) listener.onSuccess();
        }).addOnFailureListener(e -> {
            if (listener != null) listener.onError(e);
        });
    }

    // Downvote bài viết với Transaction (posts/{postId}/votes/{uid})
    public void downvotePost(String postId, String uid, OnActionResultListener listener) {
        if (postId == null || uid == null) return;
        db.runTransaction(transaction -> {
            var voteDocRef = db.collection(Constants.COL_POSTS).document(postId)
                    .collection("votes").document(uid);
            var postDocRef = db.collection(Constants.COL_POSTS).document(postId);

            var voteSnap = transaction.get(voteDocRef);
            var postSnap = transaction.get(postDocRef);

            long currentUpvotes = postSnap.exists() && postSnap.contains("upvoteCount")
                    ? postSnap.getLong("upvoteCount") : 0;

            if (voteSnap.exists() && Integer.valueOf(-1).equals(voteSnap.get("voteType", Integer.class))) {
                // Đã downvote -> Hủy downvote
                transaction.delete(voteDocRef);
                transaction.update(postDocRef, "upvoteCount", currentUpvotes + 1);
            } else {
                // Chưa downvote -> Downvote -1
                java.util.Map<String, Object> voteData = new java.util.HashMap<>();
                voteData.put("voteType", -1);
                voteData.put("votedAt", com.google.firebase.Timestamp.now());
                transaction.set(voteDocRef, voteData);
                transaction.update(postDocRef, "upvoteCount", Math.max(0, currentUpvotes - 1));
            }
            return null;
        }).addOnSuccessListener(unused -> {
            if (listener != null) listener.onSuccess();
        }).addOnFailureListener(e -> {
            if (listener != null) listener.onError(e);
        });
    }

    // Toggle Lưu bài viết vào users/{uid}/savedPosts/{postId}
    public void toggleSavePost(String postId, String uid, OnActionResultListener listener) {
        if (postId == null || uid == null) return;
        var savedDocRef = db.collection(Constants.COL_USERS).document(uid)
                .collection(Constants.SUB_SAVED_POSTS).document(postId);

        savedDocRef.get().addOnSuccessListener(snap -> {
            if (snap.exists()) {
                // Đã lưu -> Bỏ lưu
                savedDocRef.delete()
                        .addOnSuccessListener(u -> { if (listener != null) listener.onSuccess(); })
                        .addOnFailureListener(e -> { if (listener != null) listener.onError(e); });
            } else {
                // Chưa lưu -> Lưu bài
                java.util.Map<String, Object> data = new java.util.HashMap<>();
                data.put("postId", postId);
                data.put("savedAt", com.google.firebase.Timestamp.now());
                savedDocRef.set(data)
                        .addOnSuccessListener(u -> { if (listener != null) listener.onSuccess(); })
                        .addOnFailureListener(e -> { if (listener != null) listener.onError(e); });
            }
        }).addOnFailureListener(e -> {
            if (listener != null) listener.onError(e);
        });
    }

    // Tạo bài viết mới
    public void createPost(Post post, OnActionResultListener listener) {
        if (post == null) return;
        String id = post.getId() != null && !post.getId().trim().isEmpty()
                ? post.getId()
                : db.collection(Constants.COL_POSTS).document().getId();
        post.setId(id);

        db.collection(Constants.COL_POSTS).document(id)
                .set(post)
                .addOnSuccessListener(unused -> {
                    if (listener != null) listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    if (listener != null) listener.onError(e);
                });
    }

    // Cập nhật bài viết đã có
    public void updatePost(Post post, OnActionResultListener listener) {
        if (post == null || post.getId() == null) return;

        db.collection(Constants.COL_POSTS).document(post.getId())
                .set(post)
                .addOnSuccessListener(unused -> {
                    if (listener != null) listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    if (listener != null) listener.onError(e);
                });
    }

    // Xóa bài viết
    public void deletePost(String postId, OnActionResultListener listener) {
        if (postId == null || postId.isEmpty()) return;

        db.collection(Constants.COL_POSTS).document(postId)
                .delete()
                .addOnSuccessListener(unused -> {
                    if (listener != null) listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    if (listener != null) listener.onError(e);
                });
    }
}
