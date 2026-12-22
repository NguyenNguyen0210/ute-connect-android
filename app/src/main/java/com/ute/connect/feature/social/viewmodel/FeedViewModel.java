package com.ute.connect.feature.social.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.ute.connect.core.model.Post;
import com.ute.connect.core.session.SessionManager;
import com.ute.connect.feature.social.data.PostRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class FeedViewModel extends ViewModel {
    private final PostRepository repository;

    private final MutableLiveData<List<Post>> postsLiveData = new MutableLiveData<>();
    private final MutableLiveData<Map<String, Integer>> userVotesLiveData = new MutableLiveData<>(new HashMap<>());
    private final MutableLiveData<Set<String>> savedPostIdsLiveData = new MutableLiveData<>(new HashSet<>());
    private final MutableLiveData<Boolean> isLoadingLiveData = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorLiveData = new MutableLiveData<>();
    private final Set<String> pendingVotes = new HashSet<>();
    private final Set<String> pendingSaves = new HashSet<>();

    public enum FilterType {
        FOR_YOU,
        FOLLOWING,
        LATEST
    }

    private FilterType currentFilter = FilterType.FOR_YOU;

    public FeedViewModel() {
        repository = new PostRepository();
    }

    public LiveData<List<Post>> getPosts() {
        return postsLiveData;
    }

    public LiveData<Map<String, Integer>> getUserVotes() {
        return userVotesLiveData;
    }

    public LiveData<Set<String>> getSavedPostIds() {
        return savedPostIdsLiveData;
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

    public FilterType getCurrentFilter() {
        return currentFilter;
    }

    public void loadPosts(FilterType filterType) {
        this.currentFilter = filterType;
        switch (filterType) {
            case FOLLOWING:
                loadFollowingPosts();
                break;
            case LATEST:
                loadLatestPosts();
                break;
            case FOR_YOU:
            default:
                loadForYouPosts();
                break;
        }
    }

    public void refreshCurrentFeed() {
        loadPosts(currentFilter);
    }

    public void loadForYouPosts() {
        currentFilter = FilterType.FOR_YOU;
        isLoadingLiveData.setValue(true);
        String uid = SessionManager.getCurrentUid();
        repository.getForYouPosts(uid, new PostRepository.OnPostLoadedListener() {
            @Override
            public void onSuccess(List<Post> posts) {
                postsLiveData.setValue(posts);
                isLoadingLiveData.setValue(false);
                loadUserVotesForPosts(posts);
                loadSavedPostIds();
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Lỗi tải bài viết: " + e.getMessage());
                isLoadingLiveData.setValue(false);
            }
        });
    }

    public void loadFollowingPosts() {
        currentFilter = FilterType.FOLLOWING;
        isLoadingLiveData.setValue(true);
        String uid = SessionManager.getCurrentUid();
        repository.getFollowingPosts(uid, new PostRepository.OnPostLoadedListener() {
            @Override
            public void onSuccess(List<Post> posts) {
                postsLiveData.setValue(posts);
                isLoadingLiveData.setValue(false);
                loadUserVotesForPosts(posts);
                loadSavedPostIds();
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Lỗi tải bài viết: " + e.getMessage());
                isLoadingLiveData.setValue(false);
            }
        });
    }

    public void loadLatestPosts() {
        currentFilter = FilterType.LATEST;
        isLoadingLiveData.setValue(true);
        repository.getLatestPosts(new PostRepository.OnPostLoadedListener() {
            @Override
            public void onSuccess(List<Post> posts) {
                postsLiveData.setValue(posts);
                isLoadingLiveData.setValue(false);
                loadUserVotesForPosts(posts);
                loadSavedPostIds();
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Lỗi tải bài viết: " + e.getMessage());
                isLoadingLiveData.setValue(false);
            }
        });
    }

    public void loadPostsByCommunity(String communitySlug) {
        isLoadingLiveData.setValue(true);
        repository.getPostsByCommunity(communitySlug, new PostRepository.OnPostLoadedListener() {
            @Override
            public void onSuccess(List<Post> posts) {
                postsLiveData.setValue(posts);
                isLoadingLiveData.setValue(false);
                loadUserVotesForPosts(posts);
                loadSavedPostIds();
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Lỗi tải bài viết cộng đồng: " + e.getMessage());
                isLoadingLiveData.setValue(false);
            }
        });
    }

    public void loadSavedPostIds() {
        String uid = SessionManager.getCurrentUid();
        repository.getSavedPostIds(uid, new PostRepository.OnSavedPostIdsLoadedListener() {
            @Override
            public void onSuccess(Set<String> savedPostIds) {
                savedPostIdsLiveData.setValue(savedPostIds);
            }

            @Override
            public void onError(Exception e) {
                // Giữ trạng thái hiện tại nếu lỗi mạng tạm thời
            }
        });
    }

    public void toggleSavePost(String postId) {
        String uid = SessionManager.getCurrentUid();
        if (postId == null || postId.isEmpty() || uid == null || uid.isEmpty()) return;
        if (!pendingSaves.add(postId)) return;

        repository.toggleSavePost(postId, uid, new PostRepository.OnSaveToggleResultListener() {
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
            }

            @Override
            public void onError(Exception e) {
                pendingSaves.remove(postId);
                errorLiveData.setValue("Lỗi lưu bài viết: " + e.getMessage());
            }
        });
    }

    private void loadUserVotesForPosts(List<Post> posts) {
        String uid = SessionManager.getCurrentUid();
        repository.getUserVotesForPosts(posts, uid, new PostRepository.OnUserVotesLoadedListener() {
            @Override
            public void onSuccess(Map<String, Integer> userVotes) {
                userVotesLiveData.setValue(userVotes);
            }

            @Override
            public void onError(Exception e) {
                // Giữ trạng thái hiện tại nếu lỗi mạng tạm thời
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

        repository.votePost(postId, uid, targetVote, new PostRepository.OnVoteResultListener() {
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

                List<Post> currentPosts = postsLiveData.getValue();
                if (currentPosts != null) {
                    for (Post p : currentPosts) {
                        if (postId.equals(p.getId())) {
                            p.setUpvoteCount(newUpvoteCount);
                            p.setDownvoteCount(downvotes);
                            break;
                        }
                    }
                    postsLiveData.setValue(new ArrayList<>(currentPosts));
                }
            }

            @Override
            public void onError(Exception e) {
                pendingVotes.remove(postId);
                errorLiveData.setValue((targetVote == 1 ? "Lỗi upvote: " : "Lỗi downvote: ") + e.getMessage());
            }
        });
    }

}
