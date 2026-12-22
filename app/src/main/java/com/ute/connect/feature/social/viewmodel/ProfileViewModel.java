package com.ute.connect.feature.social.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.ute.connect.core.model.Comment;
import com.ute.connect.core.model.Post;
import com.ute.connect.core.model.User;
import com.ute.connect.core.session.SessionManager;
import com.ute.connect.feature.social.data.PostRepository;
import com.ute.connect.feature.social.data.ProfileRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ProfileViewModel extends ViewModel {

    public enum ProfileTab {
        POSTS,
        COMMENTS
    }

    private final ProfileRepository profileRepository;
    private final PostRepository postRepository;

    private final MutableLiveData<User> userLiveData = new MutableLiveData<>();
    private final MutableLiveData<List<Post>> userPostsLiveData = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<Comment>> userCommentsLiveData = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<Post>> savedPostsLiveData = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Map<String, Integer>> userVotesLiveData = new MutableLiveData<>(new HashMap<>());
    private final MutableLiveData<Set<String>> savedPostIdsLiveData = new MutableLiveData<>(new HashSet<>());
    private final MutableLiveData<Boolean> isLoadingLiveData = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorLiveData = new MutableLiveData<>();
    private final MutableLiveData<String> statusMessageLiveData = new MutableLiveData<>();

    private final Set<String> pendingVotes = new HashSet<>();
    private final Set<String> pendingSaves = new HashSet<>();

    private ProfileTab currentTab = ProfileTab.POSTS;
    private int pendingProfileLoads = 0;

    public ProfileViewModel() {
        profileRepository = new ProfileRepository();
        postRepository = new PostRepository();
    }

    public LiveData<User> getUser() { return userLiveData; }
    public LiveData<List<Post>> getUserPosts() { return userPostsLiveData; }
    public LiveData<List<Comment>> getUserComments() { return userCommentsLiveData; }
    public LiveData<List<Post>> getSavedPosts() { return savedPostsLiveData; }
    public LiveData<Map<String, Integer>> getUserVotes() { return userVotesLiveData; }
    public LiveData<Set<String>> getSavedPostIds() { return savedPostIdsLiveData; }
    public LiveData<Boolean> getIsLoading() { return isLoadingLiveData; }
    public LiveData<String> getError() { return errorLiveData; }
    public LiveData<String> getStatusMessage() { return statusMessageLiveData; }
    public ProfileTab getCurrentTab() { return currentTab; }

    public void setCurrentTab(ProfileTab tab) {
        this.currentTab = tab != null ? tab : ProfileTab.POSTS;
    }

    public void clearError() {
        errorLiveData.setValue(null);
    }

    public void clearStatusMessage() {
        statusMessageLiveData.setValue(null);
    }

    // Tải toàn bộ dữ liệu cho màn Hồ sơ cá nhân (Screen 15)
    public void loadProfileData() {
        String uid = SessionManager.getCurrentUid();
        isLoadingLiveData.setValue(true);
        pendingProfileLoads = 3;

        profileRepository.getUserProfile(uid, new ProfileRepository.OnUserLoadedListener() {
            @Override
            public void onSuccess(User user) {
                userLiveData.setValue(user);
                onProfilePartLoaded();
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Lỗi tải hồ sơ: " + e.getMessage());
                onProfilePartLoaded();
            }
        });

        profileRepository.getUserPosts(uid, new ProfileRepository.OnPostsLoadedListener() {
            @Override
            public void onSuccess(List<Post> posts) {
                userPostsLiveData.setValue(posts);
                loadVotesAndSavedIds(posts);
                onProfilePartLoaded();
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Lỗi tải bài viết cá nhân: " + e.getMessage());
                onProfilePartLoaded();
            }
        });

        profileRepository.getUserComments(uid, new ProfileRepository.OnCommentsLoadedListener() {
            @Override
            public void onSuccess(List<Comment> comments) {
                userCommentsLiveData.setValue(comments);
                onProfilePartLoaded();
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Lỗi tải bình luận cá nhân: " + e.getMessage());
                onProfilePartLoaded();
            }
        });
    }

    private void onProfilePartLoaded() {
        pendingProfileLoads = Math.max(0, pendingProfileLoads - 1);
        if (pendingProfileLoads == 0) {
            isLoadingLiveData.setValue(false);
        }
    }

    // Tải danh sách bài đã lưu cho màn Bài đã lưu (Screen 17)
    public void loadSavedPosts() {
        String uid = SessionManager.getCurrentUid();
        isLoadingLiveData.setValue(true);

        profileRepository.getSavedPosts(uid, new ProfileRepository.OnPostsLoadedListener() {
            @Override
            public void onSuccess(List<Post> posts) {
                savedPostsLiveData.setValue(posts);
                Set<String> savedIds = new HashSet<>();
                if (posts != null) {
                    for (Post p : posts) {
                        if (p.getId() != null) savedIds.add(p.getId());
                    }
                }
                savedPostIdsLiveData.setValue(savedIds);
                loadVotesOnly(posts);
                isLoadingLiveData.setValue(false);
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Lỗi tải bài đã lưu: " + e.getMessage());
                isLoadingLiveData.setValue(false);
            }
        });
    }

    private void loadVotesAndSavedIds(List<Post> posts) {
        loadVotesOnly(posts);
        String uid = SessionManager.getCurrentUid();
        postRepository.getSavedPostIds(uid, new PostRepository.OnSavedPostIdsLoadedListener() {
            @Override
            public void onSuccess(Set<String> savedPostIds) {
                savedPostIdsLiveData.setValue(savedPostIds);
            }

            @Override
            public void onError(Exception e) {
                // Giữ trạng thái hiện tại
            }
        });
    }

    private void loadVotesOnly(List<Post> posts) {
        String uid = SessionManager.getCurrentUid();
        postRepository.getUserVotesForPosts(posts, uid, new PostRepository.OnUserVotesLoadedListener() {
            @Override
            public void onSuccess(Map<String, Integer> userVotes) {
                userVotesLiveData.setValue(userVotes);
            }

            @Override
            public void onError(Exception e) {
                // Giữ trạng thái hiện tại
            }
        });
    }

    public void upvotePost(String postId) {
        votePost(postId, 1);
    }

    public void downvotePost(String postId) {
        votePost(postId, -1);
    }

    private void votePost(String postId, int targetVote) {
        String uid = SessionManager.getCurrentUid();
        if (postId == null || postId.isEmpty() || uid == null || uid.isEmpty()) return;
        if (!pendingVotes.add(postId)) return;

        postRepository.votePost(postId, uid, targetVote, new PostRepository.OnVoteResultListener() {
            @Override
            public void onSuccess(int newVoteState, int newUpvoteCount, Long downvotes) {
                pendingVotes.remove(postId);

                Map<String, Integer> currentVotes = userVotesLiveData.getValue();
                Map<String, Integer> updatedVotes = currentVotes != null
                        ? new HashMap<>(currentVotes) : new HashMap<>();
                if (newVoteState == 0) {
                    updatedVotes.remove(postId);
                } else {
                    updatedVotes.put(postId, newVoteState);
                }
                userVotesLiveData.setValue(updatedVotes);

                updatePostVoteCounts(userPostsLiveData, postId, newUpvoteCount, downvotes);
                updatePostVoteCounts(savedPostsLiveData, postId, newUpvoteCount, downvotes);
            }

            @Override
            public void onError(Exception e) {
                pendingVotes.remove(postId);
                errorLiveData.setValue((targetVote == 1 ? "Lỗi upvote: " : "Lỗi downvote: ") + e.getMessage());
            }
        });
    }

    private void updatePostVoteCounts(MutableLiveData<List<Post>> targetLiveData, String postId, int newUpvoteCount, Long downvotes) {
        List<Post> current = targetLiveData.getValue();
        if (current == null || current.isEmpty()) return;
        boolean changed = false;
        for (Post p : current) {
            if (postId.equals(p.getId())) {
                p.setUpvoteCount(newUpvoteCount);
                p.setDownvoteCount(downvotes);
                changed = true;
                break;
            }
        }
        if (changed) {
            targetLiveData.setValue(new ArrayList<>(current));
        }
    }

    // Toggle Lưu bài viết ở Hồ sơ cá nhân
    public void toggleSavePost(String postId) {
        String uid = SessionManager.getCurrentUid();
        if (postId == null || postId.isEmpty() || uid == null || uid.isEmpty()) return;
        if (!pendingSaves.add(postId)) return;

        postRepository.toggleSavePost(postId, uid, new PostRepository.OnSaveToggleResultListener() {
            @Override
            public void onSuccess(boolean isNowSaved) {
                pendingSaves.remove(postId);
                Set<String> current = savedPostIdsLiveData.getValue();
                Set<String> updated = current != null ? new HashSet<>(current) : new HashSet<>();
                if (isNowSaved) {
                    updated.add(postId);
                } else {
                    updated.remove(postId);
                }
                savedPostIdsLiveData.setValue(updated);
                statusMessageLiveData.setValue(isNowSaved ? "Đã lưu bài viết" : "Đã bỏ lưu bài viết");
            }

            @Override
            public void onError(Exception e) {
                pendingSaves.remove(postId);
                errorLiveData.setValue("Lỗi lưu bài viết: " + e.getMessage());
            }
        });
    }

    // Bỏ lưu tức thì ở màn Bài đã lưu (Screen 17)
    public void unsavePostImmediately(String postId) {
        String uid = SessionManager.getCurrentUid();
        if (postId == null || postId.isEmpty() || uid == null || uid.isEmpty()) return;
        if (!pendingSaves.add(postId)) return;

        // Cập nhật UI tức thì: xóa bài khỏi danh sách hiển thị ngay
        List<Post> previousList = savedPostsLiveData.getValue() != null
                ? new ArrayList<>(savedPostsLiveData.getValue()) : new ArrayList<>();
        List<Post> filteredList = new ArrayList<>();
        for (Post p : previousList) {
            if (!postId.equals(p.getId())) {
                filteredList.add(p);
            }
        }
        savedPostsLiveData.setValue(filteredList);

        Set<String> currentSavedIds = savedPostIdsLiveData.getValue();
        Set<String> updatedSavedIds = currentSavedIds != null ? new HashSet<>(currentSavedIds) : new HashSet<>();
        updatedSavedIds.remove(postId);
        savedPostIdsLiveData.setValue(updatedSavedIds);

        postRepository.toggleSavePost(postId, uid, new PostRepository.OnSaveToggleResultListener() {
            @Override
            public void onSuccess(boolean isNowSaved) {
                pendingSaves.remove(postId);
                if (isNowSaved) {
                    // Trường hợp hi hữu doc chưa tồn tại trước đó -> tải lại cho đồng bộ
                    loadSavedPosts();
                } else {
                    statusMessageLiveData.setValue("Đã bỏ lưu bài viết");
                }
            }

            @Override
            public void onError(Exception e) {
                pendingSaves.remove(postId);
                // Khôi phục danh sách nếu lỗi mạng
                savedPostsLiveData.setValue(previousList);
                Set<String> restoredIds = new HashSet<>();
                for (Post p : previousList) {
                    if (p.getId() != null) restoredIds.add(p.getId());
                }
                savedPostIdsLiveData.setValue(restoredIds);
                errorLiveData.setValue("Lỗi bỏ lưu bài viết: " + e.getMessage());
            }
        });
    }
}
