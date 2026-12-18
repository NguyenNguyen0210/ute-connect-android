package com.ute.connect.feature.social.data;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.ute.connect.core.firebase.FirebaseService;
import com.ute.connect.core.model.Comment;
import com.ute.connect.core.model.Post;
import com.ute.connect.core.model.User;
import com.ute.connect.core.session.SessionManager;
import com.ute.connect.core.utils.Constants;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ProfileRepository {
    private final FirebaseFirestore db;

    public ProfileRepository() {
        db = FirebaseService.getInstance().getFirestore();
    }

    public interface OnUserLoadedListener {
        void onSuccess(User user);
        void onError(Exception e);
    }

    public interface OnPostsLoadedListener {
        void onSuccess(List<Post> posts);
        void onError(Exception e);
    }

    public interface OnCommentsLoadedListener {
        void onSuccess(List<Comment> comments);
        void onError(Exception e);
    }

    // Lấy thông tin hồ sơ người dùng hiện tại từ users/{uid}
    public void getUserProfile(String uid, OnUserLoadedListener listener) {
        if (uid == null || uid.trim().isEmpty()) {
            if (listener != null) {
                listener.onError(new IllegalStateException("Chưa đăng nhập."));
            }
            return;
        }
        db.collection(Constants.COL_USERS).document(uid)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc != null && doc.exists()) {
                        User user = doc.toObject(User.class);
                        if (user != null) {
                            if (user.getUid() == null || user.getUid().isEmpty()) {
                                user.setUid(doc.getId());
                            }
                            if (listener != null) listener.onSuccess(user);
                            return;
                        }
                    }
                    if (listener != null) listener.onSuccess(buildEmptyUser(uid));
                })
                .addOnFailureListener(e -> {
                    if (listener != null) listener.onError(e);
                });
    }

    // Lấy danh sách bài viết do user đăng (posts where authorId == uid)
    public void getUserPosts(String uid, OnPostsLoadedListener listener) {
        if (uid == null || uid.trim().isEmpty()) {
            if (listener != null) listener.onSuccess(new ArrayList<>());
            return;
        }
        db.collection(Constants.COL_POSTS)
                .whereEqualTo("authorId", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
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
                    // Fallback lọc phía client nếu composite index chưa được triển khai
                    db.collection(Constants.COL_POSTS)
                            .orderBy("createdAt", Query.Direction.DESCENDING)
                            .limit(50)
                            .get()
                            .addOnSuccessListener(allSnaps -> {
                                List<Post> filtered = new ArrayList<>();
                                if (allSnaps != null && !allSnaps.isEmpty()) {
                                    for (Post p : allSnaps.toObjects(Post.class)) {
                                        if (uid.equals(p.getAuthorId())) {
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

    // Lấy danh sách bình luận của user qua collectionGroup("comments") + lọc bình luận mồ côi khi bài viết đã xóa
    public void getUserComments(String uid, OnCommentsLoadedListener listener) {
        if (uid == null || uid.trim().isEmpty()) {
            if (listener != null) listener.onSuccess(new ArrayList<>());
            return;
        }
        db.collectionGroup(Constants.SUB_COMMENTS)
                .whereEqualTo("authorId", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .get()
                .addOnSuccessListener(snaps -> {
                    List<Comment> comments = parseComments(snaps != null ? snaps.getDocuments() : null, null);
                    filterExistingParentPosts(comments, listener);
                })
                .addOnFailureListener(e -> {
                    // Fallback nếu thiếu collectionGroup index (authorId + createdAt)
                    db.collectionGroup(Constants.SUB_COMMENTS)
                            .get()
                            .addOnSuccessListener(allSnaps -> {
                                List<Comment> filtered = parseComments(
                                        allSnaps != null ? allSnaps.getDocuments() : null, uid);
                                Collections.sort(filtered, commentNewestFirst());
                                filterExistingParentPosts(filtered, listener);
                            })
                            .addOnFailureListener(err -> {
                                if (listener != null) listener.onError(err);
                            });
                });
    }

    private void filterExistingParentPosts(List<Comment> comments, OnCommentsLoadedListener listener) {
        if (comments == null || comments.isEmpty()) {
            if (listener != null) listener.onSuccess(new ArrayList<>());
            return;
        }
        Set<String> postIds = new HashSet<>();
        for (Comment c : comments) {
            if (c.getPostId() != null && !c.getPostId().trim().isEmpty()) {
                postIds.add(c.getPostId().trim());
            }
        }
        if (postIds.isEmpty()) {
            if (listener != null) listener.onSuccess(new ArrayList<>());
            return;
        }

        List<Task<DocumentSnapshot>> postTasks = new ArrayList<>();
        for (String postId : postIds) {
            postTasks.add(db.collection(Constants.COL_POSTS).document(postId).get());
        }
        Tasks.whenAllComplete(postTasks)
                .addOnSuccessListener(tasks -> {
                    Set<String> existingPostIds = new HashSet<>();
                    for (Task<?> task : tasks) {
                        if (task.isSuccessful() && task.getResult() instanceof DocumentSnapshot) {
                            DocumentSnapshot snap = (DocumentSnapshot) task.getResult();
                            if (snap.exists()) {
                                existingPostIds.add(snap.getId());
                            }
                        }
                    }
                    List<Comment> validComments = new ArrayList<>();
                    for (Comment c : comments) {
                        if (c.getPostId() != null && existingPostIds.contains(c.getPostId().trim())) {
                            validComments.add(c);
                        }
                    }
                    if (listener != null) listener.onSuccess(validComments);
                })
                .addOnFailureListener(e -> {
                    if (listener != null) listener.onError(e);
                });
    }

    private List<Comment> parseComments(List<DocumentSnapshot> docs, String filterAuthorId) {
        List<Comment> result = new ArrayList<>();
        if (docs == null) return result;
        for (DocumentSnapshot doc : docs) {
            Comment c = doc.toObject(Comment.class);
            if (c == null) continue;
            if (filterAuthorId != null && !filterAuthorId.equals(c.getAuthorId())) {
                continue;
            }
            if (c.getId() == null || c.getId().isEmpty()) {
                c.setId(doc.getId());
            }
            if ((c.getPostId() == null || c.getPostId().isEmpty())
                    && doc.getReference().getParent() != null
                    && doc.getReference().getParent().getParent() != null) {
                c.setPostId(doc.getReference().getParent().getParent().getId());
            }
            result.add(c);
        }
        return result;
    }

    // Lấy danh sách bài viết đã lưu từ users/{uid}/savedPosts
    public void getSavedPosts(String uid, OnPostsLoadedListener listener) {
        if (uid == null || uid.trim().isEmpty()) {
            if (listener != null) listener.onSuccess(new ArrayList<>());
            return;
        }
        db.collection(Constants.COL_USERS).document(uid)
                .collection(Constants.SUB_SAVED_POSTS)
                .orderBy("savedAt", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snaps -> fetchPostsFromSavedSnapshots(snaps != null ? snaps.getDocuments() : null, listener))
                .addOnFailureListener(e -> {
                    db.collection(Constants.COL_USERS).document(uid)
                            .collection(Constants.SUB_SAVED_POSTS)
                            .get()
                            .addOnSuccessListener(snaps -> fetchPostsFromSavedSnapshots(snaps != null ? snaps.getDocuments() : null, listener))
                            .addOnFailureListener(err -> {
                                if (listener != null) listener.onError(err);
                            });
                });
    }

    private void fetchPostsFromSavedSnapshots(List<DocumentSnapshot> savedDocs, OnPostsLoadedListener listener) {
        if (savedDocs == null || savedDocs.isEmpty()) {
            if (listener != null) listener.onSuccess(new ArrayList<>());
            return;
        }

        List<Task<DocumentSnapshot>> postTasks = new ArrayList<>();
        for (DocumentSnapshot savedDoc : savedDocs) {
            String postId = savedDoc.getString("postId");
            if (postId == null || postId.trim().isEmpty()) {
                postId = savedDoc.getId();
            }
            postTasks.add(db.collection(Constants.COL_POSTS).document(postId).get());
        }

        Tasks.whenAllComplete(postTasks)
                .addOnSuccessListener(completedTasks -> {
                    List<Post> posts = new ArrayList<>();
                    for (Task<?> task : completedTasks) {
                        if (task.isSuccessful() && task.getResult() instanceof DocumentSnapshot) {
                            DocumentSnapshot postSnap = (DocumentSnapshot) task.getResult();
                            if (postSnap.exists()) {
                                Post p = postSnap.toObject(Post.class);
                                if (p != null) {
                                    if (p.getId() == null || p.getId().isEmpty()) {
                                        p.setId(postSnap.getId());
                                    }
                                    posts.add(p);
                                }
                            }
                        }
                    }
                    if (listener != null) listener.onSuccess(posts);
                })
                .addOnFailureListener(e -> {
                    if (listener != null) listener.onError(e);
                });
    }

    private User buildEmptyUser(String uid) {
        User empty = new User(uid, SessionManager.getCurrentDisplayName(), SessionManager.getCurrentEmail());
        empty.setFaculty("");
        empty.setBio("");
        return empty;
    }

    private Comparator<Comment> commentNewestFirst() {
        return (a, b) -> {
            long ta = a.getCreatedAt() != null ? a.getCreatedAt().toDate().getTime() : 0L;
            long tb = b.getCreatedAt() != null ? b.getCreatedAt().toDate().getTime() : 0L;
            return Long.compare(tb, ta);
        };
    }
}
