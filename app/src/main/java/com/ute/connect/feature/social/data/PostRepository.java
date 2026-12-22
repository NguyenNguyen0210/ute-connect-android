package com.ute.connect.feature.social.data;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.AggregateSource;
import com.ute.connect.core.firebase.FirebaseService;
import com.ute.connect.core.model.Comment;
import com.ute.connect.core.model.Post;
import com.ute.connect.core.model.Tag;
import com.ute.connect.core.model.User;
import com.ute.connect.core.session.SessionManager;
import com.ute.connect.core.utils.Constants;
import com.ute.connect.feature.social.feed.PostFeedHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class PostRepository {
    private final FirebaseFirestore db;
    private final NotificationRepository notificationRepository;

    public PostRepository() {
        db = FirebaseService.getInstance().getFirestore();
        notificationRepository = new NotificationRepository();
    }

    public static class PostNotFoundException extends Exception {
        public PostNotFoundException(String message) {
            super(message);
        }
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

    public interface OnVoteResultListener {
        void onSuccess(int newVoteState, int newUpvoteCount, Long downvotes);
        void onError(Exception e);
    }

    public interface OnUserVoteLoadedListener {
        void onSuccess(int voteState);
        void onError(Exception e);
    }

    public interface OnUserVotesLoadedListener {
        void onSuccess(Map<String, Integer> userVotes);
        void onError(Exception e);
    }

    public interface OnCommentUpvoteResultListener {
        void onSuccess(boolean isUpvoted, int newUpvoteCount);
        void onError(Exception e);
    }

    public interface OnSavedPostIdsLoadedListener {
        void onSuccess(Set<String> savedPostIds);
        void onError(Exception e);
    }

    public interface OnSavedStateLoadedListener {
        void onSuccess(boolean isSaved);
        void onError(Exception e);
    }

    public interface OnSaveToggleResultListener {
        void onSuccess(boolean isNowSaved);
        void onError(Exception e);
    }

    public interface OnTagsLoadedListener {
        void onSuccess(List<String> tagSlugs);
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

    // Lấy bài viết "Dành cho bạn": ưu tiên cộng đồng đã tham gia, sau đó xếp theo độ phổ biến
    public void getForYouPosts(String uid, OnPostLoadedListener listener) {
        db.collection(Constants.COL_POSTS)
                .orderBy("upvoteCount", Query.Direction.DESCENDING)
                .limit(50)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<Post> candidates = new ArrayList<>();
                    if (queryDocumentSnapshots != null && !queryDocumentSnapshots.isEmpty()) {
                        candidates = queryDocumentSnapshots.toObjects(Post.class);
                    }
                    if (uid == null || uid.trim().isEmpty()) {
                        listener.onSuccess(PostFeedHelper.rankForYouPosts(candidates, null, 30));
                        return;
                    }
                    final List<Post> finalCandidates = candidates;
                    db.collection(Constants.COL_USERS).document(uid.trim())
                            .get()
                            .addOnSuccessListener(userSnap -> {
                                Set<String> joinedSet = new HashSet<>();
                                if (userSnap != null && userSnap.exists()) {
                                    User user = userSnap.toObject(User.class);
                                    if (user != null && user.getJoinedCommunities() != null) {
                                        joinedSet.addAll(user.getJoinedCommunities());
                                    }
                                }
                                listener.onSuccess(PostFeedHelper.rankForYouPosts(finalCandidates, joinedSet, 30));
                            })
                            .addOnFailureListener(e ->
                                    listener.onSuccess(PostFeedHelper.rankForYouPosts(finalCandidates, null, 30)));
                })
                .addOnFailureListener(listener::onError);
    }

    // Lấy bài viết "Đang theo dõi" dựa theo danh sách joinedCommunities thực tế của user
    public void getFollowingPosts(String uid, OnPostLoadedListener listener) {
        if (uid == null || uid.isEmpty()) {
            listener.onSuccess(new ArrayList<>());
            return;
        }
        db.collection(Constants.COL_USERS).document(uid)
                .get()
                .addOnSuccessListener(userSnap -> {
                    List<String> joined = new ArrayList<>();
                    if (userSnap.exists()) {
                        User user = userSnap.toObject(User.class);
                        if (user != null && user.getJoinedCommunities() != null) {
                            joined.addAll(user.getJoinedCommunities());
                        }
                    }
                    if (joined.isEmpty()) {
                        listener.onSuccess(new ArrayList<>());
                        return;
                    }
                    // Firestore whereIn giới hạn tối đa 10 phần tử
                    List<String> querySlugs = joined.size() > 10 ? joined.subList(0, 10) : joined;
                    db.collection(Constants.COL_POSTS)
                            .whereIn("communitySlug", querySlugs)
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
                                // Fallback lọc phía client nếu thiếu composite index
                                db.collection(Constants.COL_POSTS)
                                        .orderBy("createdAt", Query.Direction.DESCENDING)
                                        .limit(50)
                                        .get()
                                        .addOnSuccessListener(allSnaps -> {
                                            List<Post> filtered = new ArrayList<>();
                                            if (!allSnaps.isEmpty()) {
                                                Set<String> joinedSet = new HashSet<>(joined);
                                                for (Post p : allSnaps.toObjects(Post.class)) {
                                                    if (p.getCommunitySlug() != null && joinedSet.contains(p.getCommunitySlug())) {
                                                        filtered.add(p);
                                                    }
                                                }
                                            }
                                            listener.onSuccess(filtered);
                                        })
                                        .addOnFailureListener(listener::onError);
                            });
                })
                .addOnFailureListener(listener::onError);
    }

    // Lấy danh sách bài viết thuộc 1 cộng đồng cụ thể
    public void getPostsByCommunity(String communitySlug, OnPostLoadedListener listener) {
        if (communitySlug == null || communitySlug.trim().isEmpty()) {
            listener.onSuccess(new ArrayList<>());
            return;
        }
        db.collection(Constants.COL_POSTS)
                .whereEqualTo("communitySlug", communitySlug)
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
                    // Fallback filtering client-side if Firestore composite index is missing
                    db.collection(Constants.COL_POSTS)
                            .orderBy("createdAt", Query.Direction.DESCENDING)
                            .limit(50)
                            .get()
                            .addOnSuccessListener(queryDocumentSnapshots -> {
                                List<Post> filtered = new ArrayList<>();
                                if (!queryDocumentSnapshots.isEmpty()) {
                                    for (Post p : queryDocumentSnapshots.toObjects(Post.class)) {
                                        if (communitySlug.equalsIgnoreCase(p.getCommunitySlug())) {
                                            filtered.add(p);
                                        }
                                    }
                                }
                                listener.onSuccess(filtered);
                            })
                            .addOnFailureListener(listener::onError);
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
                        listener.onError(new PostNotFoundException("Không tìm thấy bài viết"));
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
                    // Gửi thông báo cho tác giả bài viết (và tác giả bình luận gốc nếu là trả lời)
                    notifyOnCommentAdded(postId, comment);
                    listener.onSuccess();
                })
                .addOnFailureListener(listener::onError);
    }

    private void notifyOnCommentAdded(String postId, Comment comment) {
        if (postId == null || postId.isEmpty() || comment == null) return;
        String actorUid = comment.getAuthorId();
        String actorName = (comment.getAuthorName() != null && !comment.getAuthorName().trim().isEmpty())
                ? comment.getAuthorName().trim() : "Sinh viên UTE";
        boolean isReply = comment.getParentCommentId() != null && !comment.getParentCommentId().trim().isEmpty();

        db.collection(Constants.COL_POSTS).document(postId)
                .get()
                .addOnSuccessListener(postSnap -> {
                    if (postSnap == null || !postSnap.exists()) return;
                    String postAuthorId = postSnap.getString("authorId");
                    String shortTitle = shortenTitle(postSnap.getString("title"));

                    // Chỉ gửi thông báo cho chủ bài viết nếu người tương tác là người khác
                    if (postAuthorId != null && !postAuthorId.trim().isEmpty()
                            && !postAuthorId.equals(actorUid)) {
                        String type = isReply ? "REPLY" : "COMMENT";
                        String message = isReply
                                ? actorName + " đã trả lời bình luận trong bài viết \"" + shortTitle + "\""
                                : actorName + " đã bình luận về bài viết \"" + shortTitle + "\"";
                        notificationRepository.createNotification(postAuthorId, type, message, postId);
                    }

                    if (isReply) {
                        db.collection(Constants.COL_POSTS).document(postId)
                                .collection(Constants.SUB_COMMENTS)
                                .document(comment.getParentCommentId())
                                .get()
                                .addOnSuccessListener(parentSnap -> {
                                    if (parentSnap != null && parentSnap.exists()) {
                                        String parentAuthorId = parentSnap.getString("authorId");
                                        if (parentAuthorId != null && !parentAuthorId.trim().isEmpty()
                                                && !parentAuthorId.equals(actorUid)
                                                && !parentAuthorId.equals(postAuthorId)) {
                                            String replyMsg = actorName + " đã trả lời bình luận của bạn trong \"" + shortTitle + "\"";
                                            notificationRepository.createNotification(parentAuthorId, "REPLY", replyMsg, postId);
                                        }
                                    }
                                });
                    }
                });
    }

    private String shortenTitle(String rawTitle) {
        if (rawTitle == null || rawTitle.trim().isEmpty()) return "bài viết của bạn";
        String trimmed = rawTitle.trim();
        return trimmed.length() > 40 ? trimmed.substring(0, 40) + "…" : trimmed;
    }

    // Upvote / Downvote bài viết bằng Transaction (posts/{postId}/votes/{uid})
    // Hỗ trợ đầy đủ: vote mới (+1/-1), bấm lại để hủy (0), hoặc đổi chiều trực tiếp (+1 <-> -1, delta ±2)
    public void votePost(String postId, String uid, int targetVote, OnVoteResultListener listener) {
        if (postId == null || postId.isEmpty() || uid == null || uid.isEmpty()) return;
        if (targetVote != 1 && targetVote != -1) return;

        DocumentReference voteDocRef = db.collection(Constants.COL_POSTS).document(postId)
                .collection(Constants.SUB_VOTES).document(uid);
        DocumentReference postDocRef = db.collection(Constants.COL_POSTS).document(postId);
        final String[] postMeta = new String[2]; // [0] = authorId, [1] = title

        db.runTransaction(transaction -> {
            DocumentSnapshot voteSnap = transaction.get(voteDocRef);
            DocumentSnapshot postSnap = transaction.get(postDocRef);

            if (!postSnap.exists()) {
                throw new IllegalStateException("Không tìm thấy bài viết");
            }

            postMeta[0] = postSnap.getString("authorId");
            postMeta[1] = postSnap.getString("title");

            long currentUpvotes = postSnap.contains("upvoteCount") && postSnap.getLong("upvoteCount") != null
                    ? postSnap.getLong("upvoteCount") : 0L;

            int oldVote = extractVoteType(voteSnap);
            int newVote = (oldVote == targetVote) ? 0 : targetVote;
            int delta = newVote - oldVote;
            long newUpvotes = currentUpvotes + delta;

            if (newVote == 0) {
                transaction.delete(voteDocRef);
            } else {
                Map<String, Object> voteData = new HashMap<>();
                voteData.put("voteType", newVote);
                voteData.put("votedAt", Timestamp.now());
                transaction.set(voteDocRef, voteData);
            }

            transaction.update(postDocRef, "upvoteCount", newUpvotes);
            return new int[]{newVote, (int) newUpvotes};
        }).addOnSuccessListener(result -> {
            if (result != null && result.length == 2) {
                // Chỉ gửi thông báo cho chủ bài viết khi người khác upvote
                if (result[0] == 1 && postMeta[0] != null && !postMeta[0].trim().isEmpty()
                        && !postMeta[0].equals(uid)) {
                    String actorName = SessionManager.getCurrentDisplayName();
                    if (actorName == null || actorName.trim().isEmpty()) {
                        actorName = "Sinh viên UTE";
                    }
                    String msg = actorName + " đã upvote bài viết \"" + shortenTitle(postMeta[1]) + "\"";
                    notificationRepository.createNotification(postMeta[0], "UPVOTE", msg, postId);
                }
                if (listener != null) {
                    countDownvotes(postId).addOnCompleteListener(task ->
                            listener.onSuccess(result[0], result[1], task.isSuccessful() ? task.getResult() : null));
                }
            }
        }).addOnFailureListener(e -> {
            if (listener != null) listener.onError(e);
        });
    }

    public void upvotePost(String postId, String uid, OnVoteResultListener listener) {
        votePost(postId, uid, 1, listener);
    }

    public void downvotePost(String postId, String uid, OnVoteResultListener listener) {
        votePost(postId, uid, -1, listener);
    }

    // Lấy trạng thái vote hiện tại của user cho 1 bài viết (1 | -1 | 0)
    public void getUserVoteForPost(String postId, String uid, OnUserVoteLoadedListener listener) {
        if (postId == null || postId.isEmpty() || uid == null || uid.isEmpty()) {
            if (listener != null) listener.onSuccess(0);
            return;
        }
        db.collection(Constants.COL_POSTS).document(postId)
                .collection(Constants.SUB_VOTES).document(uid)
                .get()
                .addOnSuccessListener(snap -> {
                    if (listener != null) listener.onSuccess(extractVoteType(snap));
                })
                .addOnFailureListener(e -> {
                    if (listener != null) listener.onError(e);
                });
    }

    public Task<Long> countDownvotes(String postId) {
        return db.collection(Constants.COL_POSTS).document(postId)
                .collection(Constants.SUB_VOTES).whereEqualTo("voteType", -1)
                .count().get(AggregateSource.SERVER)
                .onSuccessTask(snapshot -> Tasks.forResult(snapshot.getCount()));
    }

    public void getUserVotesForPosts(List<Post> posts, String uid, OnUserVotesLoadedListener listener) {
        if (posts == null || posts.isEmpty() || uid == null || uid.isEmpty()) {
            if (listener != null) listener.onSuccess(new HashMap<>());
            return;
        }

        Map<String, Integer> votes = new HashMap<>();
        List<Task<?>> tasks = new ArrayList<>();
        for (Post post : posts) {
            if (post != null && post.getId() != null && !post.getId().isEmpty()) {
                tasks.add(countDownvotes(post.getId()).addOnSuccessListener(count -> {
                    if (post.getDownvoteCount() == null) post.setDownvoteCount(count);
                }));
                tasks.add(db.collection(Constants.COL_POSTS)
                        .document(post.getId())
                        .collection(Constants.SUB_VOTES)
                        .document(uid)
                        .get().addOnSuccessListener(snapshot -> {
                            int vote = extractVoteType(snapshot);
                            if (vote != 0) votes.put(post.getId(), vote);
                        }));
            }
        }

        Tasks.whenAllComplete(tasks)
                .addOnSuccessListener(completedTasks -> {
                    if (listener != null) listener.onSuccess(votes);
                })
                .addOnFailureListener(e -> {
                    if (listener != null) listener.onError(e);
                });
    }

    // Upvote / hủy upvote bình luận bằng Transaction trên posts/{postId}/comments/{commentId}
    public void toggleUpvoteComment(String postId, String commentId, String uid, OnCommentUpvoteResultListener listener) {
        if (postId == null || postId.isEmpty() || commentId == null || commentId.isEmpty()
                || uid == null || uid.isEmpty()) {
            return;
        }

        DocumentReference commentRef = db.collection(Constants.COL_POSTS).document(postId)
                .collection(Constants.SUB_COMMENTS).document(commentId);

        db.runTransaction(transaction -> {
            DocumentSnapshot snap = transaction.get(commentRef);
            if (!snap.exists()) {
                throw new IllegalStateException("Không tìm thấy bình luận");
            }

            long currentUpvotes = snap.contains("upvoteCount") && snap.getLong("upvoteCount") != null
                    ? snap.getLong("upvoteCount") : 0L;

            List<String> upvotedBy = new ArrayList<>();
            Object rawList = snap.get("upvotedBy");
            if (rawList instanceof List<?>) {
                for (Object item : (List<?>) rawList) {
                    if (item instanceof String) {
                        upvotedBy.add((String) item);
                    }
                }
            }

            boolean nowUpvoted;
            long newUpvotes;
            if (upvotedBy.contains(uid)) {
                upvotedBy.remove(uid);
                nowUpvoted = false;
                newUpvotes = Math.max(0, currentUpvotes - 1);
            } else {
                upvotedBy.add(uid);
                nowUpvoted = true;
                newUpvotes = currentUpvotes + 1;
            }

            Map<String, Object> updates = new HashMap<>();
            updates.put("upvoteCount", newUpvotes);
            updates.put("upvotedBy", upvotedBy);
            transaction.update(commentRef, updates);

            return new int[]{nowUpvoted ? 1 : 0, (int) newUpvotes};
        }).addOnSuccessListener(result -> {
            if (listener != null && result != null && result.length == 2) {
                listener.onSuccess(result[0] == 1, result[1]);
            }
        }).addOnFailureListener(e -> {
            if (listener != null) listener.onError(e);
        });
    }

    private int extractVoteType(DocumentSnapshot voteSnap) {
        if (voteSnap == null || !voteSnap.exists()) return 0;
        Object raw = voteSnap.get("voteType");
        if (raw instanceof Number) {
            int val = ((Number) raw).intValue();
            if (val == 1 || val == -1) return val;
        }
        return 0;
    }

    // Lấy danh sách ID bài viết đã lưu của user
    public void getSavedPostIds(String uid, OnSavedPostIdsLoadedListener listener) {
        if (uid == null || uid.isEmpty()) {
            if (listener != null) listener.onSuccess(new HashSet<>());
            return;
        }
        db.collection(Constants.COL_USERS).document(uid)
                .collection(Constants.SUB_SAVED_POSTS)
                .get()
                .addOnSuccessListener(querySnaps -> {
                    Set<String> ids = new HashSet<>();
                    if (querySnaps != null) {
                        for (DocumentSnapshot doc : querySnaps.getDocuments()) {
                            ids.add(doc.getId());
                        }
                    }
                    if (listener != null) listener.onSuccess(ids);
                })
                .addOnFailureListener(e -> {
                    if (listener != null) listener.onError(e);
                });
    }

    // Kiểm tra 1 bài viết có đang được user lưu hay không
    public void isPostSaved(String postId, String uid, OnSavedStateLoadedListener listener) {
        if (postId == null || postId.isEmpty() || uid == null || uid.isEmpty()) {
            if (listener != null) listener.onSuccess(false);
            return;
        }
        db.collection(Constants.COL_USERS).document(uid)
                .collection(Constants.SUB_SAVED_POSTS).document(postId)
                .get()
                .addOnSuccessListener(snap -> {
                    if (listener != null) listener.onSuccess(snap != null && snap.exists());
                })
                .addOnFailureListener(e -> {
                    if (listener != null) listener.onError(e);
                });
    }

    // Toggle Lưu bài viết vào users/{uid}/savedPosts/{postId}
    public void toggleSavePost(String postId, String uid, OnSaveToggleResultListener listener) {
        if (postId == null || postId.isEmpty() || uid == null || uid.isEmpty()) return;
        DocumentReference savedDocRef = db.collection(Constants.COL_USERS).document(uid)
                .collection(Constants.SUB_SAVED_POSTS).document(postId);

        savedDocRef.get().addOnSuccessListener(snap -> {
            if (snap.exists()) {
                // Đã lưu -> Bỏ lưu
                savedDocRef.delete()
                        .addOnSuccessListener(u -> { if (listener != null) listener.onSuccess(false); })
                        .addOnFailureListener(e -> { if (listener != null) listener.onError(e); });
            } else {
                // Chưa lưu -> Lưu bài
                Map<String, Object> data = new HashMap<>();
                data.put("postId", postId);
                data.put("savedAt", Timestamp.now());
                savedDocRef.set(data)
                        .addOnSuccessListener(u -> { if (listener != null) listener.onSuccess(true); })
                        .addOnFailureListener(e -> { if (listener != null) listener.onError(e); });
            }
        }).addOnFailureListener(e -> {
            if (listener != null) listener.onError(e);
        });
    }

    // Lấy danh sách thẻ gợi ý từ collection tags
    public void getSuggestedTags(OnTagsLoadedListener listener) {
        db.collection(Constants.COL_TAGS)
                .orderBy("postCount", Query.Direction.DESCENDING)
                .limit(20)
                .get()
                .addOnSuccessListener(snaps -> {
                    List<String> tagSlugs = new ArrayList<>();
                    if (snaps != null) {
                        for (DocumentSnapshot doc : snaps.getDocuments()) {
                            Tag tag = doc.toObject(Tag.class);
                            String slug = (tag != null && tag.getSlug() != null && !tag.getSlug().isEmpty())
                                    ? tag.getSlug() : doc.getId();
                            if (!tagSlugs.contains(slug)) {
                                tagSlugs.add(slug);
                            }
                        }
                    }
                    if (listener != null) listener.onSuccess(tagSlugs);
                })
                .addOnFailureListener(e -> {
                    db.collection(Constants.COL_TAGS)
                            .limit(20)
                            .get()
                            .addOnSuccessListener(snaps -> {
                                List<String> tagSlugs = new ArrayList<>();
                                if (snaps != null) {
                                    for (DocumentSnapshot doc : snaps.getDocuments()) {
                                        if (!tagSlugs.contains(doc.getId())) {
                                            tagSlugs.add(doc.getId());
                                        }
                                    }
                                }
                                if (listener != null) listener.onSuccess(tagSlugs);
                            })
                            .addOnFailureListener(err -> {
                                if (listener != null) listener.onError(err);
                            });
                });
    }

    // Tạo bài viết mới và tăng postCount của cộng đồng + user
    public void createPost(Post post, OnActionResultListener listener) {
        if (post == null) return;
        String id = post.getId() != null && !post.getId().trim().isEmpty()
                ? post.getId()
                : db.collection(Constants.COL_POSTS).document().getId();
        post.setId(id);

        db.collection(Constants.COL_POSTS).document(id)
                .set(post)
                .addOnSuccessListener(unused -> {
                    adjustPostCounts(post.getCommunitySlug(), post.getAuthorId(), 1);
                    if (listener != null) listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    if (listener != null) listener.onError(e);
                });
    }

    // Cập nhật chỉ các trường được chỉnh sửa (giữ nguyên upvoteCount, commentCount, createdAt, authorId, authorName)
    public void updatePost(Post post, OnActionResultListener listener) {
        if (post == null || post.getId() == null || post.getId().isEmpty()) return;

        Map<String, Object> updates = new HashMap<>();
        updates.put("postType", post.getPostType());
        updates.put("title", post.getTitle());
        updates.put("content", post.getContent());
        updates.put("tags", post.getTags() != null ? post.getTags() : new ArrayList<>());
        updates.put("imageUrl", post.getImageUrl() != null ? post.getImageUrl() : "");

        db.collection(Constants.COL_POSTS).document(post.getId())
                .update(updates)
                .addOnSuccessListener(unused -> {
                    if (listener != null) listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    if (listener != null) listener.onError(e);
                });
    }

    // Xóa bài viết và giảm postCount của cộng đồng + user
    public void deletePost(String postId, String communitySlug, String authorId, OnActionResultListener listener) {
        if (postId == null || postId.isEmpty()) return;

        db.collection(Constants.COL_POSTS).document(postId)
                .delete()
                .addOnSuccessListener(unused -> {
                    adjustPostCounts(communitySlug, authorId, -1);
                    if (listener != null) listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    if (listener != null) listener.onError(e);
                });
    }

    // Gửi báo cáo vi phạm bài viết lên collection reports
    public void reportPost(String postId, String reporterUid, String reason, OnActionResultListener listener) {
        if (postId == null || postId.trim().isEmpty()
                || reporterUid == null || reporterUid.trim().isEmpty()
                || reason == null || reason.trim().isEmpty()) {
            if (listener != null) {
                listener.onError(new IllegalArgumentException("Thông tin báo cáo không hợp lệ."));
            }
            return;
        }
        Map<String, Object> reportData = new HashMap<>();
        reportData.put("postId", postId.trim());
        reportData.put("reporterUid", reporterUid.trim());
        reportData.put("reason", reason.trim());
        reportData.put("createdAt", FieldValue.serverTimestamp());

        db.collection(Constants.COL_REPORTS).document()
                .set(reportData)
                .addOnSuccessListener(unused -> {
                    if (listener != null) listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    if (listener != null) listener.onError(e);
                });
    }

    private void adjustPostCounts(String communitySlug, String authorId, int delta) {
        if (communitySlug != null && !communitySlug.isEmpty()) {
            DocumentReference commRef = db.collection(Constants.COL_COMMUNITIES).document(communitySlug);
            db.runTransaction(transaction -> {
                DocumentSnapshot snap = transaction.get(commRef);
                if (snap.exists()) {
                    long current = snap.contains("postCount") && snap.getLong("postCount") != null
                            ? snap.getLong("postCount") : 0L;
                    transaction.update(commRef, "postCount", Math.max(0, current + delta));
                }
                return null;
            });
        }
        if (authorId != null && !authorId.isEmpty()) {
            DocumentReference userRef = db.collection(Constants.COL_USERS).document(authorId);
            db.runTransaction(transaction -> {
                DocumentSnapshot snap = transaction.get(userRef);
                if (snap.exists()) {
                    long current = snap.contains("postCount") && snap.getLong("postCount") != null
                            ? snap.getLong("postCount") : 0L;
                    transaction.update(userRef, "postCount", Math.max(0, current + delta));
                }
                return null;
            });
        }
    }
}
