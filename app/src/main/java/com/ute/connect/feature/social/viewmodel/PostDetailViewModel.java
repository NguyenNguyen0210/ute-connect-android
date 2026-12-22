package com.ute.connect.feature.social.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.Timestamp;
import com.ute.connect.core.model.Comment;
import com.ute.connect.core.model.Post;
import com.ute.connect.core.session.SessionManager;
import com.ute.connect.feature.social.data.PostRepository;
import com.ute.connect.feature.social.feed.PostDetailHelper;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class PostDetailViewModel extends ViewModel {
    private final PostRepository repository;

    private final MutableLiveData<Post> postLiveData = new MutableLiveData<>();
    private final MutableLiveData<Integer> userVoteLiveData = new MutableLiveData<>(0);
    private final MutableLiveData<Boolean> isSavedLiveData = new MutableLiveData<>(false);
    private final MutableLiveData<List<Comment>> commentsLiveData = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoadingLiveData = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorLiveData = new MutableLiveData<>();
    private final MutableLiveData<String> statusMessageLiveData = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isCommentAddedLiveData = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isPostDeletedLiveData = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> isReportingLiveData = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> reportSubmittedLiveData = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> postNotFoundLiveData = new MutableLiveData<>(false);

    private boolean isVotingPost = false;
    private boolean isTogglingSave = false;
    private final Set<String> pendingCommentVotes = new HashSet<>();

    public PostDetailViewModel() {
        repository = new PostRepository();
    }

    public LiveData<Post> getPost() {
        return postLiveData;
    }

    public LiveData<Integer> getUserVote() {
        return userVoteLiveData;
    }

    public LiveData<Boolean> getIsSaved() {
        return isSavedLiveData;
    }

    public LiveData<List<Comment>> getComments() {
        return commentsLiveData;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoadingLiveData;
    }

    public LiveData<String> getError() {
        return errorLiveData;
    }

    public void clearError() {
        errorLiveData.setValue(null);
    }

    public LiveData<String> getStatusMessage() {
        return statusMessageLiveData;
    }

    public void clearStatusMessage() {
        statusMessageLiveData.setValue(null);
    }

    public LiveData<Boolean> getIsCommentAdded() {
        return isCommentAddedLiveData;
    }

    public LiveData<Boolean> getIsPostDeleted() {
        return isPostDeletedLiveData;
    }

    public LiveData<Boolean> getIsReporting() {
        return isReportingLiveData;
    }

    public LiveData<Boolean> getReportSubmitted() {
        return reportSubmittedLiveData;
    }

    public void consumeReportSubmitted() {
        reportSubmittedLiveData.setValue(false);
    }

    public LiveData<Boolean> getPostNotFound() {
        return postNotFoundLiveData;
    }

    public void loadPostAndComments(String postId) {
        if (postId == null || postId.trim().isEmpty()) {
            postNotFoundLiveData.setValue(true);
            isLoadingLiveData.setValue(false);
            return;
        }

        postNotFoundLiveData.setValue(false);
        isLoadingLiveData.setValue(true);
        loadUserVote(postId);
        loadSavedState(postId);
        repository.getPostById(postId, new PostRepository.OnSinglePostLoadedListener() {
            @Override
            public void onSuccess(Post post) {
                postNotFoundLiveData.setValue(false);
                postLiveData.setValue(post);
                repository.countDownvotes(postId).addOnSuccessListener(count -> {
                    if (postLiveData.getValue() == post && post.getDownvoteCount() == null) {
                        post.setDownvoteCount(count);
                        postLiveData.setValue(post);
                    }
                });
                loadComments(postId);
            }

            @Override
            public void onError(Exception e) {
                if (e instanceof PostRepository.PostNotFoundException) {
                    postNotFoundLiveData.setValue(true);
                } else {
                    errorLiveData.setValue("Lỗi tải bài viết: " + e.getMessage());
                }
                isLoadingLiveData.setValue(false);
            }
        });
    }

    public void loadComments(String postId) {
        repository.getCommentsForPost(postId, new PostRepository.OnCommentsLoadedListener() {
            @Override
            public void onSuccess(List<Comment> comments) {
                commentsLiveData.setValue(comments);
                isLoadingLiveData.setValue(false);
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Lỗi tải bình luận: " + e.getMessage());
                isLoadingLiveData.setValue(false);
            }
        });
    }

    public void sendComment(String postId, String authorId, String authorName, String content, String parentCommentId) {
        if (postId == null || content == null || content.trim().isEmpty()) return;

        String commentId = "cmt_" + UUID.randomUUID().toString().substring(0, 8);
        String name = (authorName != null && !authorName.isEmpty()) ? authorName : "Sinh viên UTE";

        Comment comment = new Comment(
                commentId,
                postId,
                authorId,
                name,
                content.trim(),
                parentCommentId,
                0,
                Timestamp.now()
        );

        isLoadingLiveData.setValue(true);
        repository.addComment(postId, comment, new PostRepository.OnCommentAddedListener() {
            @Override
            public void onSuccess() {
                isCommentAddedLiveData.setValue(true);
                // Reload comments & update local comment count
                Post p = postLiveData.getValue();
                if (p != null) {
                    p.setCommentCount(p.getCommentCount() + 1);
                    postLiveData.setValue(p);
                }
                loadComments(postId);
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Lỗi gửi bình luận: " + e.getMessage());
                isLoadingLiveData.setValue(false);
            }
        });
    }

    private void loadUserVote(String postId) {
        String uid = SessionManager.getCurrentUid();
        repository.getUserVoteForPost(postId, uid, new PostRepository.OnUserVoteLoadedListener() {
            @Override
            public void onSuccess(int voteState) {
                userVoteLiveData.setValue(voteState);
            }

            @Override
            public void onError(Exception e) {
                // Giữ nguyên trạng thái mặc định nếu lỗi
            }
        });
    }

    public void upvotePost(String postId, String uid) {
        votePost(postId, uid, 1);
    }

    public void downvotePost(String postId, String uid) {
        votePost(postId, uid, -1);
    }

    private void votePost(String postId, String uid, int targetVote) {
        if (postId == null || postId.isEmpty() || uid == null || uid.isEmpty()) return;
        if (isVotingPost) return;
        isVotingPost = true;

        repository.votePost(postId, uid, targetVote, new PostRepository.OnVoteResultListener() {
            @Override
            public void onSuccess(int newVoteState, int newUpvoteCount, Long downvotes) {
                isVotingPost = false;
                userVoteLiveData.setValue(newVoteState);
                Post current = postLiveData.getValue();
                if (current != null) {
                    current.setUpvoteCount(newUpvoteCount);
                    current.setDownvoteCount(downvotes);
                    postLiveData.setValue(current);
                } else {
                    loadPostAndComments(postId);
                }
            }

            @Override
            public void onError(Exception e) {
                isVotingPost = false;
                errorLiveData.setValue((targetVote == 1 ? "Lỗi upvote: " : "Lỗi downvote: ") + e.getMessage());
            }
        });
    }

    public void toggleUpvoteComment(String postId, String commentId, String uid) {
        if (postId == null || postId.isEmpty() || commentId == null || commentId.isEmpty()
                || uid == null || uid.isEmpty()) {
            return;
        }
        if (!pendingCommentVotes.add(commentId)) return;

        repository.toggleUpvoteComment(postId, commentId, uid, new PostRepository.OnCommentUpvoteResultListener() {
            @Override
            public void onSuccess(boolean isUpvoted, int newUpvoteCount) {
                pendingCommentVotes.remove(commentId);
                List<Comment> currentComments = commentsLiveData.getValue();
                if (currentComments != null) {
                    for (Comment c : currentComments) {
                        if (commentId.equals(c.getId())) {
                            c.setUpvoteCount(newUpvoteCount);
                            List<String> upvotedBy = c.getUpvotedBy() != null
                                    ? new ArrayList<>(c.getUpvotedBy()) : new ArrayList<>();
                            if (isUpvoted) {
                                if (!upvotedBy.contains(uid)) upvotedBy.add(uid);
                            } else {
                                upvotedBy.remove(uid);
                            }
                            c.setUpvotedBy(upvotedBy);
                            break;
                        }
                    }
                    commentsLiveData.setValue(new ArrayList<>(currentComments));
                }
            }

            @Override
            public void onError(Exception e) {
                pendingCommentVotes.remove(commentId);
                errorLiveData.setValue("Lỗi upvote bình luận: " + e.getMessage());
            }
        });
    }

    private void loadSavedState(String postId) {
        String uid = SessionManager.getCurrentUid();
        repository.isPostSaved(postId, uid, new PostRepository.OnSavedStateLoadedListener() {
            @Override
            public void onSuccess(boolean isSaved) {
                isSavedLiveData.setValue(isSaved);
            }

            @Override
            public void onError(Exception e) {
                // Giữ trạng thái mặc định nếu lỗi
            }
        });
    }

    public void toggleSavePost(String postId, String uid) {
        if (postId == null || postId.isEmpty() || uid == null || uid.isEmpty()) return;
        if (isTogglingSave) return;
        isTogglingSave = true;

        repository.toggleSavePost(postId, uid, new PostRepository.OnSaveToggleResultListener() {
            @Override
            public void onSuccess(boolean isNowSaved) {
                isTogglingSave = false;
                isSavedLiveData.setValue(isNowSaved);
                statusMessageLiveData.setValue(isNowSaved ? "Đã lưu bài viết" : "Đã bỏ lưu bài viết");
            }

            @Override
            public void onError(Exception e) {
                isTogglingSave = false;
                errorLiveData.setValue("Lỗi lưu bài viết: " + e.getMessage());
            }
        });
    }

    public void deletePost(String postId) {
        if (postId == null || postId.isEmpty()) return;
        isLoadingLiveData.setValue(true);
        Post current = postLiveData.getValue();
        String communitySlug = current != null ? current.getCommunitySlug() : null;
        String authorId = current != null ? current.getAuthorId() : SessionManager.getCurrentUid();

        repository.deletePost(postId, communitySlug, authorId, new PostRepository.OnActionResultListener() {
            @Override
            public void onSuccess() {
                isLoadingLiveData.setValue(false);
                statusMessageLiveData.setValue("Đã xóa bài viết thành công!");
                isPostDeletedLiveData.setValue(true);
            }

            @Override
            public void onError(Exception e) {
                isLoadingLiveData.setValue(false);
                errorLiveData.setValue("Lỗi xóa bài viết: " + e.getMessage());
            }
        });
    }

    public void reportPost(String postId, String reason) {
        if (Boolean.TRUE.equals(isReportingLiveData.getValue())) {
            return;
        }
        Post current = postLiveData.getValue();
        if (current == null || postId == null || postId.trim().isEmpty()) {
            errorLiveData.setValue("Dữ liệu bài viết chưa sẵn sàng.");
            return;
        }
        String currentUid = SessionManager.getCurrentUid();
        if (!PostDetailHelper.canReport(currentUid, current.getAuthorId())) {
            errorLiveData.setValue("Bạn không thể tự báo cáo bài viết của chính mình.");
            return;
        }
        isReportingLiveData.setValue(true);
        repository.reportPost(postId, currentUid, reason, new PostRepository.OnActionResultListener() {
            @Override
            public void onSuccess() {
                isReportingLiveData.setValue(false);
                reportSubmittedLiveData.setValue(true);
                statusMessageLiveData.setValue("Đã gửi báo cáo vi phạm. Cảm ơn bạn đã đóng góp!");
            }

            @Override
            public void onError(Exception e) {
                isReportingLiveData.setValue(false);
                String msg = e != null && e.getMessage() != null ? e.getMessage() : "Lỗi không xác định";
                errorLiveData.setValue("Không thể gửi báo cáo: " + msg);
            }
        });
    }
}
