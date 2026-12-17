package com.ute.connect.feature.social.feed;

import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.ute.connect.R;
import com.ute.connect.core.model.Community;
import com.ute.connect.core.model.Post;
import com.ute.connect.core.model.Tag;
import com.ute.connect.core.ui.PostAdapter;
import com.ute.connect.core.utils.Constants;
import com.ute.connect.databinding.FragmentSearchBinding;
import com.ute.connect.feature.social.viewmodel.SearchViewModel;

import java.util.List;

public class SearchFragment extends Fragment implements
        PostAdapter.PostInteractionListener,
        SearchHistoryAdapter.OnHistoryClickListener,
        SearchTagAdapter.OnTagResultClickListener,
        SearchCommunityAdapter.OnCommunityResultClickListener {

    private FragmentSearchBinding binding;
    private SearchViewModel viewModel;
    private SearchHistoryStore historyStore;

    private SearchHistoryAdapter historyAdapter;
    private SearchTagAdapter tagAdapter;
    private SearchCommunityAdapter communityAdapter;
    private PostAdapter postAdapter;

    private boolean isLoadingIndex = false;
    private int matchedTagsCount = 0;
    private int matchedCommunitiesCount = 0;
    private int matchedPostsCount = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentSearchBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(SearchViewModel.class);
        historyStore = new SearchHistoryStore(requireContext());

        historyAdapter = new SearchHistoryAdapter(this);
        tagAdapter = new SearchTagAdapter(this);
        communityAdapter = new SearchCommunityAdapter(this);
        postAdapter = new PostAdapter(this);

        binding.recyclerViewHistory.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerViewHistory.setAdapter(historyAdapter);

        binding.recyclerViewTagResults.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerViewTagResults.setAdapter(tagAdapter);

        binding.recyclerViewCommunityResults.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerViewCommunityResults.setAdapter(communityAdapter);

        binding.recyclerViewPostResults.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerViewPostResults.setAdapter(postAdapter);

        syncUiWithViewModelState();
        setupListeners();
        observeViewModel();
        refreshHistoryList();

        viewModel.loadSearchIndex();
    }

    private void syncUiWithViewModelState() {
        SearchViewModel.SearchFilter filter = viewModel.getCurrentFilter();
        if (filter == SearchViewModel.SearchFilter.POSTS) {
            binding.chipGroupSearchFilter.check(R.id.chipFilterPosts);
        } else if (filter == SearchViewModel.SearchFilter.TAGS) {
            binding.chipGroupSearchFilter.check(R.id.chipFilterTags);
        } else {
            binding.chipGroupSearchFilter.check(R.id.chipFilterAll);
        }

        String savedQuery = viewModel.getCurrentQuery();
        if (savedQuery != null && !savedQuery.isEmpty()) {
            binding.etSearchQuery.setText(savedQuery);
            binding.etSearchQuery.setSelection(savedQuery.length());
        }
        updateModeVisibility(savedQuery != null ? savedQuery : "");
    }

    private void setupListeners() {
        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        // Nút xóa nhanh ×
        binding.btnClearSearch.setOnClickListener(v -> {
            binding.etSearchQuery.setText("");
            binding.etSearchQuery.requestFocus();
            viewModel.setQuery("");
            updateModeVisibility("");
        });

        binding.btnClearHistory.setOnClickListener(v -> {
            historyStore.clearHistory();
            refreshHistoryList();
        });

        binding.etSearchQuery.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String query = s != null ? s.toString().trim() : "";
                updateModeVisibility(query);
                viewModel.setQuery(query);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        binding.etSearchQuery.setOnEditorActionListener((v, actionId, event) -> {
            boolean isSearchAction = actionId == EditorInfo.IME_ACTION_SEARCH
                    || actionId == EditorInfo.IME_ACTION_DONE
                    || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN);
            if (isSearchAction) {
                submitCurrentQuery();
                return true;
            }
            return false;
        });

        binding.chipGroupSearchFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(R.id.chipFilterPosts)) {
                viewModel.setFilter(SearchViewModel.SearchFilter.POSTS);
            } else if (checkedIds.contains(R.id.chipFilterTags)) {
                viewModel.setFilter(SearchViewModel.SearchFilter.TAGS);
            } else if (checkedIds.contains(R.id.chipFilterAll)) {
                viewModel.setFilter(SearchViewModel.SearchFilter.ALL);
            }
        });
    }

    private void observeViewModel() {
        viewModel.getIsLoading().observe(getViewLifecycleOwner(), isLoading -> {
            isLoadingIndex = Boolean.TRUE.equals(isLoading);
            binding.progressBarSearch.setVisibility(isLoadingIndex ? View.VISIBLE : View.GONE);
            updateEmptyResultsVisibility();
        });

        viewModel.getMatchedTags().observe(getViewLifecycleOwner(), tags -> {
            matchedTagsCount = tags != null ? tags.size() : 0;
            boolean visible = matchedTagsCount > 0;
            binding.tvSectionTags.setVisibility(visible ? View.VISIBLE : View.GONE);
            binding.recyclerViewTagResults.setVisibility(visible ? View.VISIBLE : View.GONE);
            tagAdapter.submitList(tags);
            updateEmptyResultsVisibility();
        });

        viewModel.getMatchedCommunities().observe(getViewLifecycleOwner(), communities -> {
            matchedCommunitiesCount = communities != null ? communities.size() : 0;
            boolean visible = matchedCommunitiesCount > 0;
            binding.tvSectionCommunities.setVisibility(visible ? View.VISIBLE : View.GONE);
            binding.recyclerViewCommunityResults.setVisibility(visible ? View.VISIBLE : View.GONE);
            communityAdapter.submitList(communities);
            updateEmptyResultsVisibility();
        });

        viewModel.getMatchedPosts().observe(getViewLifecycleOwner(), posts -> {
            matchedPostsCount = posts != null ? posts.size() : 0;
            boolean visible = matchedPostsCount > 0;
            binding.tvSectionPosts.setVisibility(visible ? View.VISIBLE : View.GONE);
            binding.recyclerViewPostResults.setVisibility(visible ? View.VISIBLE : View.GONE);
            postAdapter.submitList(posts);
            updateEmptyResultsVisibility();
        });

        viewModel.getUserVotes().observe(getViewLifecycleOwner(), votes -> {
            postAdapter.setUserVotes(votes);
        });

        viewModel.getSavedPostIds().observe(getViewLifecycleOwner(), savedIds -> {
            postAdapter.setSavedPostIds(savedIds);
        });

        viewModel.getError().observe(getViewLifecycleOwner(), errorMsg -> {
            if (errorMsg != null && !errorMsg.isEmpty()) {
                Toast.makeText(requireContext(), errorMsg, Toast.LENGTH_SHORT).show();
                viewModel.clearError();
            }
        });
    }

    private void submitCurrentQuery() {
        String query = binding.etSearchQuery.getText() != null
                ? binding.etSearchQuery.getText().toString().trim() : "";
        if (!query.isEmpty()) {
            historyStore.addQuery(query);
            refreshHistoryList();
            viewModel.setQuery(query);
            hideKeyboard();
        }
    }

    private void saveCurrentQueryIfNotEmpty() {
        if (binding == null || binding.etSearchQuery.getText() == null) return;
        String query = binding.etSearchQuery.getText().toString().trim();
        if (!query.isEmpty()) {
            historyStore.addQuery(query);
            refreshHistoryList();
        }
    }

    private void refreshHistoryList() {
        List<String> history = historyStore.getHistory();
        boolean hasHistory = !history.isEmpty();
        historyAdapter.submitList(history);
        binding.recyclerViewHistory.setVisibility(hasHistory ? View.VISIBLE : View.GONE);
        binding.tvEmptyHistory.setVisibility(hasHistory ? View.GONE : View.VISIBLE);
        binding.btnClearHistory.setVisibility(hasHistory ? View.VISIBLE : View.GONE);
    }

    private void updateModeVisibility(String query) {
        if (binding == null) return;
        boolean hasQuery = query != null && !query.trim().isEmpty();
        binding.layoutRecentSearches.setVisibility(hasQuery ? View.GONE : View.VISIBLE);
        binding.layoutSearchResults.setVisibility(hasQuery ? View.VISIBLE : View.GONE);
        binding.btnClearSearch.setAlpha(hasQuery ? 1.0f : 0.45f);
        updateEmptyResultsVisibility();
    }

    private void updateEmptyResultsVisibility() {
        if (binding == null) return;
        String query = viewModel.getCurrentQuery();
        boolean hasQuery = query != null && !query.isEmpty();
        boolean hasAnyResult = matchedTagsCount > 0 || matchedCommunitiesCount > 0 || matchedPostsCount > 0;

        if (hasQuery && !isLoadingIndex && !hasAnyResult) {
            binding.tvEmptyResults.setText(getString(R.string.format_empty_search_results, query));
            binding.tvEmptyResults.setVisibility(View.VISIBLE);
        } else {
            binding.tvEmptyResults.setVisibility(View.GONE);
        }
    }

    private void hideKeyboard() {
        if (getView() == null) return;
        InputMethodManager imm = (InputMethodManager) requireContext()
                .getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(getView().getWindowToken(), 0);
        }
    }

    @Override
    public void onHistoryClick(@NonNull String query) {
        binding.etSearchQuery.setText(query);
        binding.etSearchQuery.setSelection(query.length());
        historyStore.addQuery(query);
        refreshHistoryList();
        hideKeyboard();
    }

    @Override
    public void onTagResultClick(@NonNull Tag tag) {
        if (getView() != null && tag.getSlug() != null) {
            saveCurrentQueryIfNotEmpty();
            Bundle args = new Bundle();
            args.putString(Constants.ARG_TAG_SLUG, tag.getSlug());
            Navigation.findNavController(getView()).navigate(R.id.action_search_to_tagDetail, args);
        }
    }

    @Override
    public void onCommunityResultClick(@NonNull Community community) {
        if (getView() != null && community.getSlug() != null) {
            saveCurrentQueryIfNotEmpty();
            Bundle args = new Bundle();
            args.putString(Constants.ARG_COMMUNITY_SLUG, community.getSlug());
            Navigation.findNavController(getView()).navigate(R.id.action_search_to_communityDetail, args);
        }
    }

    @Override
    public void onPostClick(@NonNull Post post) {
        if (getView() != null && post.getId() != null) {
            saveCurrentQueryIfNotEmpty();
            Bundle args = new Bundle();
            args.putString(Constants.ARG_POST_ID, post.getId());
            Navigation.findNavController(getView()).navigate(R.id.action_search_to_postDetail, args);
        }
    }

    @Override
    public void onUpvoteClick(@NonNull Post post) {
        if (post.getId() != null) {
            viewModel.upvotePost(post.getId());
        }
    }

    @Override
    public void onDownvoteClick(@NonNull Post post) {
        if (post.getId() != null) {
            viewModel.downvotePost(post.getId());
        }
    }

    @Override
    public void onSaveClick(@NonNull Post post) {
        if (post.getId() != null) {
            viewModel.toggleSavePost(post.getId());
        }
    }

    @Override
    public void onTagClick(@NonNull String tagSlug) {
        if (getView() != null && !tagSlug.trim().isEmpty()) {
            saveCurrentQueryIfNotEmpty();
            Bundle args = new Bundle();
            args.putString(Constants.ARG_TAG_SLUG, tagSlug);
            Navigation.findNavController(getView()).navigate(R.id.action_search_to_tagDetail, args);
        }
    }

    @Override
    public void onCommunityClick(@NonNull String communitySlug) {
        if (getView() != null && !communitySlug.trim().isEmpty()) {
            saveCurrentQueryIfNotEmpty();
            Bundle args = new Bundle();
            args.putString(Constants.ARG_COMMUNITY_SLUG, communitySlug);
            Navigation.findNavController(getView()).navigate(R.id.action_search_to_communityDetail, args);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
