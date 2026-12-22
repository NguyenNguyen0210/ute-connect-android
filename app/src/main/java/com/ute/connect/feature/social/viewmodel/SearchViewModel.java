package com.ute.connect.feature.social.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.ute.connect.core.model.Community;
import com.ute.connect.core.model.Post;
import com.ute.connect.core.model.Tag;
import com.ute.connect.core.session.SessionManager;
import com.ute.connect.feature.social.data.PostRepository;
import com.ute.connect.feature.social.data.TagRepository;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

public class SearchViewModel extends ViewModel {

    public enum SearchFilter {
        ALL,
        POSTS,
        TAGS
    }

    private static final Pattern DIACRITICS_PATTERN = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");

    private final TagRepository tagRepository;
    private final PostRepository postRepository;

    private final List<Post> allPostsCache = new ArrayList<>();
    private final List<Tag> allTagsCache = new ArrayList<>();
    private final List<Community> allCommunitiesCache = new ArrayList<>();

    private final MutableLiveData<List<Post>> matchedPostsLiveData = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<Tag>> matchedTagsLiveData = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<Community>> matchedCommunitiesLiveData = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Map<String, Integer>> userVotesLiveData = new MutableLiveData<>(new HashMap<>());
    private final MutableLiveData<Set<String>> savedPostIdsLiveData = new MutableLiveData<>(new HashSet<>());
    private final MutableLiveData<Boolean> isLoadingLiveData = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorLiveData = new MutableLiveData<>();

    private final Set<String> pendingVotes = new HashSet<>();
    private final Set<String> pendingSaves = new HashSet<>();

    private String currentQuery = "";
    private SearchFilter currentFilter = SearchFilter.ALL;
    private int pendingLoads = 0;

    public SearchViewModel() {
        tagRepository = new TagRepository();
        postRepository = new PostRepository();
    }

    public LiveData<List<Post>> getMatchedPosts() { return matchedPostsLiveData; }
    public LiveData<List<Tag>> getMatchedTags() { return matchedTagsLiveData; }
    public LiveData<List<Community>> getMatchedCommunities() { return matchedCommunitiesLiveData; }
    public LiveData<Map<String, Integer>> getUserVotes() { return userVotesLiveData; }
    public LiveData<Set<String>> getSavedPostIds() { return savedPostIdsLiveData; }
    public LiveData<Boolean> getIsLoading() { return isLoadingLiveData; }
    public LiveData<String> getError() { return errorLiveData; }
    public SearchFilter getCurrentFilter() { return currentFilter; }
    public String getCurrentQuery() { return currentQuery; }

    public void clearError() {
        errorLiveData.setValue(null);
    }

    public void loadSearchIndex() {
        isLoadingLiveData.setValue(true);
        pendingLoads = 3;

        tagRepository.getSearchablePosts(new TagRepository.OnPostsLoadedListener() {
            @Override
            public void onSuccess(List<Post> posts) {
                allPostsCache.clear();
                if (posts != null) allPostsCache.addAll(posts);
                loadVotesAndSaved(allPostsCache);
                onIndexPartLoaded();
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Lỗi tải dữ liệu bài viết: " + e.getMessage());
                onIndexPartLoaded();
            }
        });

        tagRepository.getAllTags(new TagRepository.OnTagsListLoadedListener() {
            @Override
            public void onSuccess(List<Tag> tags) {
                allTagsCache.clear();
                if (tags != null) allTagsCache.addAll(tags);
                onIndexPartLoaded();
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Lỗi tải danh sách thẻ: " + e.getMessage());
                onIndexPartLoaded();
            }
        });

        tagRepository.getSearchableCommunities(new TagRepository.OnCommunitiesLoadedListener() {
            @Override
            public void onSuccess(List<Community> communities) {
                allCommunitiesCache.clear();
                if (communities != null) allCommunitiesCache.addAll(communities);
                onIndexPartLoaded();
            }

            @Override
            public void onError(Exception e) {
                onIndexPartLoaded();
            }
        });
    }

    private void onIndexPartLoaded() {
        pendingLoads = Math.max(0, pendingLoads - 1);
        if (pendingLoads == 0) {
            isLoadingLiveData.setValue(false);
        }
        applySearch();
    }

    public void setQuery(String query) {
        this.currentQuery = query != null ? query.trim() : "";
        applySearch();
    }

    public void setFilter(SearchFilter filter) {
        this.currentFilter = filter != null ? filter : SearchFilter.ALL;
        applySearch();
    }

    private void applySearch() {
        if (currentQuery.isEmpty()) {
            matchedPostsLiveData.setValue(new ArrayList<>());
            matchedTagsLiveData.setValue(new ArrayList<>());
            matchedCommunitiesLiveData.setValue(new ArrayList<>());
            return;
        }

        String normalizedQuery = normalizeText(currentQuery);
        String strippedHashQuery = normalizedQuery.startsWith("#")
                ? normalizedQuery.substring(1).trim() : normalizedQuery;

        List<Post> filteredPosts = new ArrayList<>();
        if (currentFilter == SearchFilter.ALL || currentFilter == SearchFilter.POSTS) {
            for (Post p : allPostsCache) {
                if (matchesPost(p, normalizedQuery, strippedHashQuery)) {
                    filteredPosts.add(p);
                }
            }
        }

        List<Tag> filteredTags = new ArrayList<>();
        if (currentFilter == SearchFilter.ALL || currentFilter == SearchFilter.TAGS) {
            for (Tag t : allTagsCache) {
                if (matchesTag(t, normalizedQuery, strippedHashQuery)) {
                    filteredTags.add(t);
                }
            }
        }

        List<Community> filteredCommunities = new ArrayList<>();
        if (currentFilter == SearchFilter.ALL) {
            for (Community c : allCommunitiesCache) {
                if (matchesCommunity(c, normalizedQuery)) {
                    filteredCommunities.add(c);
                }
            }
        }

        matchedPostsLiveData.setValue(filteredPosts);
        matchedTagsLiveData.setValue(filteredTags);
        matchedCommunitiesLiveData.setValue(filteredCommunities);
    }

    private boolean matchesPost(Post p, String query, String strippedHash) {
        if (p == null) return false;
        if (containsNormalized(p.getTitle(), query)) return true;
        if (containsNormalized(p.getContent(), query)) return true;
        if (containsNormalized(p.getCommunityName(), query)) return true;
        if (containsNormalized(p.getCommunitySlug(), query)) return true;
        if (containsNormalized(p.getAuthorName(), query)) return true;
        if (p.getTags() != null) {
            for (String tag : p.getTags()) {
                if (containsNormalized(tag, strippedHash)) return true;
            }
        }
        return false;
    }

    private boolean matchesTag(Tag t, String query, String strippedHash) {
        if (t == null) return false;
        return containsNormalized(t.getSlug(), strippedHash)
                || containsNormalized(t.getCode(), strippedHash)
                || containsNormalized(t.getTitle(), query);
    }

    private boolean matchesCommunity(Community c, String query) {
        if (c == null) return false;
        return containsNormalized(c.getName(), query)
                || containsNormalized(c.getSlug(), query)
                || containsNormalized(c.getDescription(), query);
    }

    private boolean containsNormalized(String source, String normalizedQuery) {
        if (source == null || source.isEmpty() || normalizedQuery.isEmpty()) return false;
        return normalizeText(source).contains(normalizedQuery);
    }

    private String normalizeText(String input) {
        if (input == null) return "";
        String lower = input.toLowerCase(Locale.ROOT).replace('đ', 'd');
        String decomposed = Normalizer.normalize(lower, Normalizer.Form.NFD);
        return DIACRITICS_PATTERN.matcher(decomposed).replaceAll("").trim();
    }

    private void loadVotesAndSaved(List<Post> posts) {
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

                for (Post p : allPostsCache) {
                    if (postId.equals(p.getId())) {
                        p.setUpvoteCount(newUpvoteCount);
                        p.setDownvoteCount(downvotes);
                        break;
                    }
                }
                applySearch();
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
