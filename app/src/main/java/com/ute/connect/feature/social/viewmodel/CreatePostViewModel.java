package com.ute.connect.feature.social.viewmodel;

import android.content.Context;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.Timestamp;
import com.ute.connect.core.model.Community;
import com.ute.connect.core.model.Post;
import com.ute.connect.core.session.SessionManager;
import com.ute.connect.core.storage.MediaStorageService;
import com.ute.connect.feature.social.data.CommunityRepository;
import com.ute.connect.feature.social.data.PostRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class CreatePostViewModel extends ViewModel {
    private final PostRepository repository;
    private final CommunityRepository communityRepository;

    private final MutableLiveData<Post> editingPostLiveData = new MutableLiveData<>();
    private final MutableLiveData<List<Community>> communitiesLiveData = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<String>> suggestedTagsLiveData = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoadingLiveData = new MutableLiveData<>(false);
    private final MutableLiveData<String> statusMessageLiveData = new MutableLiveData<>();
    private final MutableLiveData<String> errorLiveData = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isSuccessLiveData = new MutableLiveData<>();

    public CreatePostViewModel() {
        repository = new PostRepository();
        communityRepository = new CommunityRepository();
    }

    public LiveData<Post> getEditingPost() {
        return editingPostLiveData;
    }

    public LiveData<List<Community>> getCommunities() {
        return communitiesLiveData;
    }

    public LiveData<List<String>> getSuggestedTags() {
        return suggestedTagsLiveData;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoadingLiveData;
    }

    public LiveData<String> getStatusMessage() {
        return statusMessageLiveData;
    }

    public LiveData<String> getError() {
        return errorLiveData;
    }

    public LiveData<Boolean> getIsSuccess() {
        return isSuccessLiveData;
    }

    public void loadCommunities() {
        communityRepository.getAllCommunities(new CommunityRepository.OnCommunitiesLoadedListener() {
            @Override
            public void onSuccess(List<Community> communities) {
                communitiesLiveData.setValue(communities != null ? communities : new ArrayList<>());
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Không thể tải danh sách cộng đồng: " + e.getMessage());
            }
        });
    }

    public void loadSuggestedTags() {
        repository.getSuggestedTags(new PostRepository.OnTagsLoadedListener() {
            @Override
            public void onSuccess(List<String> tagSlugs) {
                suggestedTagsLiveData.setValue(tagSlugs);
            }

            @Override
            public void onError(Exception e) {
                // Giữ danh sách gợi ý mặc định nếu lỗi mạng
            }
        });
    }

    public void loadEditPost(String postId) {
        if (postId == null || postId.trim().isEmpty()) return;
        isLoadingLiveData.setValue(true);
        repository.getPostById(postId, new PostRepository.OnSinglePostLoadedListener() {
            @Override
            public void onSuccess(Post post) {
                editingPostLiveData.setValue(post);
                isLoadingLiveData.setValue(false);
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Lỗi tải bài viết: " + e.getMessage());
                isLoadingLiveData.setValue(false);
            }
        });
    }

    public void submitPost(Context context, String editPostId, String communitySlug,
                           String communityName, String postType, String title,
                           String content, List<String> tags, Uri selectedImageUri,
                           String existingImageUrl) {
        if (title == null || title.trim().isEmpty()) {
            errorLiveData.setValue("Vui lòng nhập tiêu đề bài viết");
            return;
        }
        if (content == null || content.trim().isEmpty()) {
            errorLiveData.setValue("Vui lòng nhập nội dung bài viết");
            return;
        }

        boolean isEditing = (editPostId != null && !editPostId.trim().isEmpty());
        Post existing = editingPostLiveData.getValue();
        String finalSlug = isEditing && existing != null && existing.getCommunitySlug() != null
                ? existing.getCommunitySlug()
                : (communitySlug != null ? communitySlug.trim() : "");
        String finalName = isEditing && existing != null && existing.getCommunityName() != null
                ? existing.getCommunityName()
                : (communityName != null ? communityName.trim() : "");
        if (finalSlug.isEmpty() || finalName.isEmpty()) {
            errorLiveData.setValue("Vui lòng chọn cộng đồng trước khi đăng bài");
            return;
        }

        isLoadingLiveData.setValue(true);

        String targetPostId = isEditing ? editPostId : "post_" + UUID.randomUUID().toString().substring(0, 8);

        // Trường hợp 1: Có chọn ảnh mới -> Upload lên R2 trước
        if (selectedImageUri != null && context != null) {
            statusMessageLiveData.setValue("Đang tải ảnh lên...");
            MediaStorageService.getInstance().uploadPostImage(context, selectedImageUri, targetPostId, new MediaStorageService.UploadCallback() {
                @Override
                public void onSuccess(@NonNull String publicUrl) {
                    savePostToFirestore(targetPostId, finalSlug, finalName, postType, title, content, tags, publicUrl, isEditing);
                }

                @Override
                public void onError(@NonNull String message) {
                    isLoadingLiveData.setValue(false);
                    errorLiveData.setValue("Tải ảnh lên thất bại: " + message
                            + ". Nội dung bài viết đã được giữ nguyên, vui lòng thử lại hoặc gỡ ảnh.");
                }
            });
        } else {
            // Trường hợp 2: Không có ảnh mới
            savePostToFirestore(targetPostId, finalSlug, finalName, postType, title, content, tags, existingImageUrl, isEditing);
        }
    }

    private void savePostToFirestore(String postId, String communitySlug, String communityName,
                                     String postType, String title, String content,
                                     List<String> tags, String imageUrl, boolean isEditing) {
        statusMessageLiveData.setValue("Đang lưu bài viết...");
        String uid = SessionManager.getCurrentUid();
        String name = SessionManager.getCurrentDisplayName();

        Post existing = editingPostLiveData.getValue();
        Post p = new Post(
                postId,
                (isEditing && existing != null && existing.getAuthorId() != null) ? existing.getAuthorId() : uid,
                (isEditing && existing != null && existing.getAuthorName() != null) ? existing.getAuthorName() : name,
                communitySlug,
                communityName,
                postType != null ? postType : "DISCUSSION",
                title.trim(),
                content.trim(),
                tags,
                imageUrl != null ? imageUrl : "",
                (isEditing && existing != null) ? existing.getUpvoteCount() : 0,
                (isEditing && existing != null) ? existing.getCommentCount() : 0,
                (isEditing && existing != null && existing.getCreatedAt() != null) ? existing.getCreatedAt() : Timestamp.now()
        );

        PostRepository.OnActionResultListener listener = new PostRepository.OnActionResultListener() {
            @Override
            public void onSuccess() {
                isLoadingLiveData.setValue(false);
                isSuccessLiveData.setValue(true);
            }

            @Override
            public void onError(Exception e) {
                isLoadingLiveData.setValue(false);
                errorLiveData.setValue("Lỗi lưu bài viết: " + e.getMessage());
            }
        };

        if (isEditing) {
            repository.updatePost(p, listener);
        } else {
            repository.createPost(p, listener);
        }
    }
}
