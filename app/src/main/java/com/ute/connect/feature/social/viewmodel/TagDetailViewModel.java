package com.ute.connect.feature.social.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.ute.connect.core.model.Post;
import com.ute.connect.core.model.Tag;
import com.ute.connect.core.session.SessionManager;
import com.ute.connect.core.utils.Constants;
import com.ute.connect.feature.social.data.PostRepository;
import com.ute.connect.feature.social.data.TagRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class TagDetailViewModel extends ViewModel {

    public enum PostTypeFilter {
        ALL,
        DISCUSSION,
        QA
    }

    private final TagRepository tagRepository;
    private final PostRepository postRepository;

    private final MutableLiveData<Tag> tagLiveData = new MutableLiveData<>();
    private final MutableLiveData<List<Post>> postsLiveData = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Map<String, Integer>> userVotesLiveData = new MutableLiveData<>(new HashMap<>());
    private final MutableLiveData<Set<String>> savedPostIdsLiveData = new MutableLiveData<>(new HashSet<>());
    private final MutableLiveData<Boolean> isLoadingLiveData = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorLiveData = new MutableLiveData<>();

    private final Set<String> pendingVotes = new HashSet<>();
    private final Set<String> pendingSaves = new HashSet<>();

    private String currentTagSlug = "";
    private PostTypeFilter currentFilter = PostTypeFilter.ALL;

    public TagDetailViewModel() {
        tagRepository = new TagRepository();
        postRepository = new PostRepository();
    }

    public LiveData<Tag> getTag() { return tagLiveData; }
    public LiveData<List<Post>> getPosts() { return postsLiveData; }
    public LiveData<Map<String, Integer>> getUserVotes() { return userVotesLiveData; }
    public LiveData<Set<String>> getSavedPostIds() { return savedPostIdsLiveData; }
    public LiveData<Boolean> getIsLoading() { return isLoadingLiveData; }
    public LiveData<String> getError() { return errorLiveData; }
    public PostTypeFilter getCurrentFilter() { return currentFilter; }

    public void clearError() {
        errorLiveData.setValue(null);
    }

    public void loadTagAndPosts(String tagSlug) {
        if (tagSlug == null || tagSlug.trim().isEmpty()) {
            this.currentTagSlug = "";
            postsLiveData.setValue(new ArrayList<>());
            isLoadingLiveData.setValue(false);
            return;
        }
        this.currentTagSlug = tagSlug.trim();
        isLoadingLiveData.setValue(true);

        tagRepository.getTagBySlug(currentTagSlug, new TagRepository.OnTagLoadedListener() {
            @Override
            public void onSuccess(Tag tag) {
                tagLiveData.setValue(tag);
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Lỗi tải thông tin thẻ: " + e.getMessage());
            }
        });

        loadPostsForCurrentFilter();
    }

    public void setFilter(PostTypeFilter filter) {
        this.currentFilter = filter != null ? filter : PostTypeFilter.ALL;
        loadPostsForCurrentFilter();
    }

    public void refresh() {
        loadTagAndPosts(currentTagSlug);
    }

    private void loadPostsForCurrentFilter() {
        isLoadingLiveData.setValue(true);
        String postTypeArg = null;
        if (currentFilter == PostTypeFilter.DISCUSSION) {
            postTypeArg = Constants.POST_TYPE_DISCUSSION;
        } else if (currentFilter == PostTypeFilter.QA) {
            postTypeArg = Constants.POST_TYPE_QA;
        }

        tagRepository.getPostsByTag(currentTagSlug, postTypeArg, new TagRepository.OnPostsLoadedListener() {
            @Override
            public void onSuccess(List<Post> posts) {
                postsLiveData.setValue(posts);
                isLoadingLiveData.setValue(false);
                loadUserVotesAndSaved(posts);
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Lỗi tải bài viết theo thẻ: " + e.getMessage());
                isLoadingLiveData.setValue(false);
            }
        });
    }

    private void loadUserVotesAndSaved(List<Post> posts) {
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
            }

            @Override
            public void onError(Exception e) {
                pendingSaves.remove(postId);
                errorLiveData.setValue("Lỗi lưu bài viết: " + e.getMessage());
            }
        });
    }
}
