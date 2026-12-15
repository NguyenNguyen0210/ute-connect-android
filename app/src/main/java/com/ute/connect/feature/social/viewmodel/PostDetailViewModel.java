package com.ute.connect.feature.social.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.Timestamp;
import com.ute.connect.core.model.Comment;
import com.ute.connect.core.model.Post;
import com.ute.connect.feature.social.data.PostRepository;

import java.util.List;
import java.util.UUID;

public class PostDetailViewModel extends ViewModel {
    private final PostRepository repository;

    private final MutableLiveData<Post> postLiveData = new MutableLiveData<>();
    private final MutableLiveData<List<Comment>> commentsLiveData = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoadingLiveData = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorLiveData = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isCommentAddedLiveData = new MutableLiveData<>();

    public PostDetailViewModel() {
        repository = new PostRepository();
    }

    public LiveData<Post> getPost() {
        return postLiveData;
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

    public LiveData<Boolean> getIsCommentAdded() {
        return isCommentAddedLiveData;
    }

    public void loadPostAndComments(String postId) {
        if (postId == null || postId.isEmpty()) return;

        isLoadingLiveData.setValue(true);
        repository.getPostById(postId, new PostRepository.OnSinglePostLoadedListener() {
            @Override
            public void onSuccess(Post post) {
                postLiveData.setValue(post);
                loadComments(postId);
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Lỗi tải bài viết: " + e.getMessage());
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

    public void upvotePost(String postId, String uid) {
        if (postId == null || uid == null) return;
        repository.upvotePost(postId, uid, new PostRepository.OnActionResultListener() {
            @Override
            public void onSuccess() {
                loadPostAndComments(postId);
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Lỗi upvote: " + e.getMessage());
            }
        });
    }

    public void downvotePost(String postId, String uid) {
        if (postId == null || uid == null) return;
        repository.downvotePost(postId, uid, new PostRepository.OnActionResultListener() {
            @Override
            public void onSuccess() {
                loadPostAndComments(postId);
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Lỗi downvote: " + e.getMessage());
            }
        });
    }

    public void toggleSavePost(String postId, String uid) {
        if (postId == null || uid == null) return;
        repository.toggleSavePost(postId, uid, new PostRepository.OnActionResultListener() {
            @Override
            public void onSuccess() {
                errorLiveData.setValue("Đã cập nhật bài viết đã lưu");
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Lỗi lưu bài viết: " + e.getMessage());
            }
        });
    }

    public void deletePost(String postId) {
        if (postId == null || postId.isEmpty()) return;
        isLoadingLiveData.setValue(true);
        repository.deletePost(postId, new PostRepository.OnActionResultListener() {
            @Override
            public void onSuccess() {
                isLoadingLiveData.setValue(false);
                errorLiveData.setValue("Đã xóa bài viết thành công!");
                // Bạn có thể thông báo qua một LiveData khác (ví dụ isSuccessLiveData)
                // để đóng màn hình hoặc cập nhật UI
            }

            @Override
            public void onError(Exception e) {
                isLoadingLiveData.setValue(false);
                errorLiveData.setValue("Lỗi xóa bài viết: " + e.getMessage());
            }
        });
    }
}
