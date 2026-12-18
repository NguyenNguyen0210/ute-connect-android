package com.ute.connect.feature.social.feed;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.ute.connect.R;
import com.ute.connect.core.model.Post;
import com.ute.connect.core.session.SessionManager;
import com.ute.connect.core.ui.PostAdapter;
import com.ute.connect.databinding.FragmentHomeFeedBinding;
import com.ute.connect.feature.social.viewmodel.FeedViewModel;

public class HomeFeedFragment extends Fragment implements PostAdapter.PostInteractionListener {

    private FragmentHomeFeedBinding binding;
    private FeedViewModel viewModel;
    private PostAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeFeedBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Khởi tạo ViewModel và Adapter
        viewModel = new ViewModelProvider(this).get(FeedViewModel.class);
        adapter = new PostAdapter(this);

        binding.recyclerViewPosts.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerViewPosts.setAdapter(adapter);

        // Lắng nghe sự kiện click Tìm kiếm
        binding.btnSearch.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_home_to_search)
        );

        // Đồng bộ chip theo bộ lọc hiện tại của ViewModel (giữ đúng tab khi quay lại từ Chi tiết bài viết)
        FeedViewModel.FilterType currentFilter = viewModel.getCurrentFilter();
        if (currentFilter == FeedViewModel.FilterType.FOLLOWING) {
            binding.chipGroupFilter.check(R.id.chipFollowing);
        } else if (currentFilter == FeedViewModel.FilterType.LATEST) {
            binding.chipGroupFilter.check(R.id.chipLatest);
        } else {
            binding.chipGroupFilter.check(R.id.chipForYou);
        }

        // Lắng nghe chọn tab filter
        binding.chipGroupFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(R.id.chipForYou)) {
                viewModel.loadForYouPosts();
            } else if (checkedIds.contains(R.id.chipFollowing)) {
                viewModel.loadFollowingPosts();
            } else if (checkedIds.contains(R.id.chipLatest)) {
                viewModel.loadLatestPosts();
            }
        });

        // Kéo xuống để làm mới
        binding.swipeRefreshLayout.setOnRefreshListener(() -> viewModel.refreshCurrentFeed());

        // Lắng nghe dữ liệu từ ViewModel
        observeViewModel();

        // Chỉ tải dữ liệu bảng tin khi phiên đã xác minh email (tránh đọc dữ liệu riêng lúc chưa xác minh)
        if (SessionManager.isEmailVerifiedNow()) {
            viewModel.refreshCurrentFeed();
        }
    }

    private void observeViewModel() {
        // Lắng nghe danh sách bài viết
        viewModel.getPosts().observe(getViewLifecycleOwner(), posts -> {
            if (posts != null && !posts.isEmpty()) {
                binding.recyclerViewPosts.setVisibility(View.VISIBLE);
                binding.layoutEmptyState.setVisibility(View.GONE);
                adapter.submitList(posts);
            } else {
                binding.recyclerViewPosts.setVisibility(View.GONE);
                binding.layoutEmptyState.setVisibility(View.VISIBLE);
            }
        });

        // Lắng nghe trạng thái vote của user để highlight nút upvote/downvote
        viewModel.getUserVotes().observe(getViewLifecycleOwner(), votes -> {
            adapter.setUserVotes(votes);
        });

        // Lắng nghe danh sách bài đã lưu để đồng bộ nút Lưu / Đã lưu
        viewModel.getSavedPostIds().observe(getViewLifecycleOwner(), savedIds -> {
            adapter.setSavedPostIds(savedIds);
        });

        // Lắng nghe trạng thái đang tải
        viewModel.getIsLoading().observe(getViewLifecycleOwner(), isLoading -> {
            binding.swipeRefreshLayout.setRefreshing(isLoading);
        });

        viewModel.getError().observe(getViewLifecycleOwner(), errorMsg -> {
            if (errorMsg != null && !errorMsg.isEmpty()) {
                Toast.makeText(requireContext(), errorMsg, Toast.LENGTH_SHORT).show();
                viewModel.clearError();
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void onPostClick(@NonNull Post post) {
        if (getView() != null && post.getId() != null) {
            Bundle args = new Bundle();
            args.putString("postId", post.getId());
            Navigation.findNavController(getView()).navigate(R.id.action_home_to_postDetail, args);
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
        if (getView() != null) {
            Bundle args = new Bundle();
            args.putString("tagSlug", tagSlug);
            Navigation.findNavController(getView()).navigate(R.id.action_home_to_tagDetail, args);
        }
    }

    @Override
    public void onCommunityClick(@NonNull String communitySlug) {
        if (getView() != null) {
            Bundle args = new Bundle();
            args.putString("communitySlug", communitySlug);
            Navigation.findNavController(getView()).navigate(R.id.action_home_to_communityDetail, args);
        }
    }
}