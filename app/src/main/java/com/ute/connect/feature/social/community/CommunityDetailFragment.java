package com.ute.connect.feature.social.community;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.ute.connect.R;
import com.ute.connect.core.model.Community;
import com.ute.connect.core.model.Post;
import com.ute.connect.core.ui.PostAdapter;
import com.ute.connect.databinding.FragmentCommunityDetailBinding;
import com.ute.connect.feature.social.viewmodel.CommunityViewModel;
import com.ute.connect.feature.social.viewmodel.FeedViewModel;

import java.util.Locale;

public class CommunityDetailFragment extends Fragment implements PostAdapter.PostInteractionListener {

    private FragmentCommunityDetailBinding binding;
    private CommunityViewModel communityViewModel;
    private FeedViewModel feedViewModel;
    private PostAdapter postAdapter;
    private CommunityMemberAdapter memberAdapter;

    private String communitySlug = "";
    private Community currentCommunity = null;
    private int currentTabIndex = 0;
    private boolean hasPosts = false;
    private boolean hasMembers = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentCommunityDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getArguments() != null) {
            String argSlug = getArguments().getString("communitySlug");
            if (argSlug != null && !argSlug.trim().isEmpty()) {
                communitySlug = argSlug;
            }
        }

        communityViewModel = new ViewModelProvider(this).get(CommunityViewModel.class);
        feedViewModel = new ViewModelProvider(this).get(FeedViewModel.class);
        postAdapter = new PostAdapter(this);
        memberAdapter = new CommunityMemberAdapter();

        binding.recyclerViewTabContent.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerViewTabContent.setAdapter(postAdapter);

        binding.recyclerViewMembers.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerViewMembers.setAdapter(memberAdapter);

        setupListeners();
        observeViewModels();
        syncTabChipWithState();

        if (communitySlug.isEmpty()) {
            binding.btnBannerJoin.setVisibility(View.GONE);
            binding.tvBannerTitle.setText(R.string.error_community_not_found);
            binding.tvBannerDesc.setVisibility(View.GONE);
            binding.tvBannerStats.setVisibility(View.GONE);
            binding.tvEmptyPosts.setText(R.string.error_community_not_found);
            binding.tvEmptyPosts.setVisibility(View.VISIBLE);
            return;
        }

        communityViewModel.loadCommunityBySlug(communitySlug);
        communityViewModel.loadUserJoinedCommunities();
        communityViewModel.loadCommunityMembers(communitySlug);

        // Load posts for this specific community
        feedViewModel.loadPostsByCommunity(communitySlug);
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        if (binding != null) {
            int checkedId = binding.chipGroupTabs.getCheckedChipId();
            if (checkedId == R.id.chipTabAbout) {
                currentTabIndex = 1;
            } else if (checkedId == R.id.chipTabMembers) {
                currentTabIndex = 2;
            } else {
                currentTabIndex = 0;
            }
            renderCurrentTab();
        }
    }

    private void syncTabChipWithState() {
        if (binding == null) return;
        if (currentTabIndex == 1) {
            binding.chipGroupTabs.check(R.id.chipTabAbout);
        } else if (currentTabIndex == 2) {
            binding.chipGroupTabs.check(R.id.chipTabMembers);
        } else {
            binding.chipGroupTabs.check(R.id.chipTabPosts);
        }
        renderCurrentTab();
    }

    @Override
    public void onResume() {
        super.onResume();
        // Cập nhật lại trạng thái tham gia khi quay lại màn hình
        if (communityViewModel != null) {
            communityViewModel.loadUserJoinedCommunities();
        }
    }

    private void setupListeners() {
        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        binding.btnBannerJoin.setOnClickListener(v -> {
            if (currentCommunity != null) {
                communityViewModel.toggleJoinCommunity(currentCommunity);
            }
        });

        binding.chipGroupTabs.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(R.id.chipTabPosts)) {
                selectTab(0);
            } else if (checkedIds.contains(R.id.chipTabAbout)) {
                selectTab(1);
            } else if (checkedIds.contains(R.id.chipTabMembers)) {
                selectTab(2);
            }
        });

        binding.swipeRefreshLayout.setOnRefreshListener(() -> {
            communityViewModel.loadCommunityBySlug(communitySlug);
            communityViewModel.loadCommunityMembers(communitySlug);
            feedViewModel.loadPostsByCommunity(communitySlug);
        });
    }

    private void selectTab(int tabIndex) {
        currentTabIndex = tabIndex;
        renderCurrentTab();
    }

    private void renderCurrentTab() {
        if (binding == null) return;

        if (currentTabIndex == 0) {
            binding.recyclerViewTabContent.setVisibility(hasPosts ? View.VISIBLE : View.GONE);
            binding.tvEmptyPosts.setVisibility(hasPosts ? View.GONE : View.VISIBLE);
            binding.layoutAboutTab.setVisibility(View.GONE);
            binding.layoutMembersTab.setVisibility(View.GONE);
        } else if (currentTabIndex == 1) {
            binding.recyclerViewTabContent.setVisibility(View.GONE);
            binding.tvEmptyPosts.setVisibility(View.GONE);
            binding.layoutAboutTab.setVisibility(View.VISIBLE);
            binding.layoutMembersTab.setVisibility(View.GONE);
        } else if (currentTabIndex == 2) {
            binding.recyclerViewTabContent.setVisibility(View.GONE);
            binding.tvEmptyPosts.setVisibility(View.GONE);
            binding.layoutAboutTab.setVisibility(View.GONE);
            binding.layoutMembersTab.setVisibility(View.VISIBLE);
            binding.recyclerViewMembers.setVisibility(hasMembers ? View.VISIBLE : View.GONE);
            binding.tvEmptyMembers.setVisibility(hasMembers ? View.GONE : View.VISIBLE);
        }
    }

    private void observeViewModels() {
        communityViewModel.getCurrentCommunity().observe(getViewLifecycleOwner(), community -> {
            if (community != null) {
                currentCommunity = community;
                binding.tvToolbarTitle.setText(community.getName() != null ? community.getName() : "");
                binding.tvBannerTitle.setText(community.getName() != null ? community.getName() : "");
                binding.tvBannerIcon.setText(community.getIconEmoji() != null ? community.getIconEmoji() : "💬");
                String desc = community.getDescription() != null ? community.getDescription() : "";
                binding.tvBannerDesc.setText(desc);
                binding.tvAboutDescription.setText(desc);

                String membersStr = (community.getMemberCount() / 1000.0 >= 1.0)
                    ? String.format(Locale.US, "%.1fk", community.getMemberCount() / 1000.0)
                    : String.valueOf(community.getMemberCount());

                String statsText = getString(R.string.format_community_stats, membersStr, String.valueOf(community.getPostCount()));
                binding.tvBannerStats.setText(statsText);
                binding.tvAboutStats.setText(statsText);
            }
        });

        communityViewModel.getJoinedSlugs().observe(getViewLifecycleOwner(), slugs -> {
            if (slugs != null) {
                boolean isJoined = slugs.contains(communitySlug);
                if (isJoined) {
                    binding.btnBannerJoin.setText(R.string.action_joined);
                    binding.btnBannerJoin.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.ute_primary_soft));
                    binding.btnBannerJoin.setTextColor(ContextCompat.getColor(requireContext(), R.color.ute_primary));
                    binding.tvAboutMembershipStatus.setText(R.string.community_about_status_joined);
                } else {
                    binding.btnBannerJoin.setText(R.string.action_join);
                    binding.btnBannerJoin.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.ute_primary));
                    binding.btnBannerJoin.setTextColor(ContextCompat.getColor(requireContext(), R.color.ute_white));
                    binding.tvAboutMembershipStatus.setText(R.string.community_about_status_not_joined);
                }
            }
        });

        communityViewModel.getMembers().observe(getViewLifecycleOwner(), members -> {
            hasMembers = members != null && !members.isEmpty();
            memberAdapter.submitList(members);
            if (currentTabIndex == 2) {
                renderCurrentTab();
            }
        });

        communityViewModel.getIsLoading().observe(getViewLifecycleOwner(), isLoading -> {
            binding.swipeRefreshLayout.setRefreshing(isLoading);
        });

        communityViewModel.getError().observe(getViewLifecycleOwner(), errorMsg -> {
            if (errorMsg != null && !errorMsg.isEmpty()) {
                Toast.makeText(requireContext(), errorMsg, Toast.LENGTH_SHORT).show();
                communityViewModel.clearError();
            }
        });

        feedViewModel.getPosts().observe(getViewLifecycleOwner(), posts -> {
            hasPosts = posts != null && !posts.isEmpty();
            postAdapter.submitList(posts);
            if (currentTabIndex == 0) {
                renderCurrentTab();
            }
        });

        feedViewModel.getUserVotes().observe(getViewLifecycleOwner(), votes -> {
            postAdapter.setUserVotes(votes);
        });

        feedViewModel.getSavedPostIds().observe(getViewLifecycleOwner(), savedIds -> {
            postAdapter.setSavedPostIds(savedIds);
        });

        feedViewModel.getError().observe(getViewLifecycleOwner(), errorMsg -> {
            if (errorMsg != null && !errorMsg.isEmpty()) {
                Toast.makeText(requireContext(), errorMsg, Toast.LENGTH_SHORT).show();
                feedViewModel.clearError();
            }
        });
    }

    // Post Interaction Listeners
    @Override
    public void onPostClick(@NonNull Post post) {
        if (getView() != null && post.getId() != null) {
            Bundle args = new Bundle();
            args.putString("postId", post.getId());
            Navigation.findNavController(getView()).navigate(R.id.action_communityDetail_to_postDetail, args);
        }
    }

    @Override
    public void onUpvoteClick(@NonNull Post post) {
        if (post.getId() != null) {
            feedViewModel.upvotePost(post.getId());
        }
    }

    @Override
    public void onDownvoteClick(@NonNull Post post) {
        if (post.getId() != null) {
            feedViewModel.downvotePost(post.getId());
        }
    }

    @Override
    public void onSaveClick(@NonNull Post post) {
        if (post.getId() != null) {
            feedViewModel.toggleSavePost(post.getId());
        }
    }

    @Override
    public void onTagClick(@NonNull String tagSlug) {
        if (getView() != null) {
            Bundle args = new Bundle();
            args.putString("tagSlug", tagSlug);
            Navigation.findNavController(getView()).navigate(R.id.action_communityDetail_to_tagDetail, args);
        }
    }

    @Override
    public void onCommunityClick(@NonNull String communitySlug) {
        // Already in community detail, can ignore or pop back if same
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
