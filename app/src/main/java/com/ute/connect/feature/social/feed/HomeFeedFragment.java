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

        // Tải danh sách bài viết mặc định (Dành cho bạn)
        viewModel.loadForYouPosts();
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

        // Lắng nghe trạng thái đang tải
        viewModel.getIsLoading().observe(getViewLifecycleOwner(), isLoading -> {
            binding.swipeRefreshLayout.setRefreshing(isLoading);
        });

        viewModel.getError().observe(getViewLifecycleOwner(), errorMsg -> {
            if (errorMsg != null) {
                Toast.makeText(requireContext(), errorMsg, Toast.LENGTH_SHORT).show();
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
        Toast.makeText(requireContext(), "Upvote bài viết: " + post.getTitle(), Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onDownvoteClick(@NonNull Post post) {
        Toast.makeText(requireContext(), "Downvote bài viết: " + post.getTitle(), Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onSaveClick(@NonNull Post post) {
        Toast.makeText(requireContext(), "Lưu bài viết: " + post.getTitle(), Toast.LENGTH_SHORT).show();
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