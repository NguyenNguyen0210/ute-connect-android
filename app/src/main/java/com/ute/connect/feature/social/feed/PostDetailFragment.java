package com.ute.connect.feature.social.feed;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.bumptech.glide.Glide;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.ute.connect.R;
import com.ute.connect.core.model.Comment;
import com.ute.connect.core.model.Post;
import com.ute.connect.core.session.SessionManager;
import com.ute.connect.core.ui.CommentAdapter;
import com.ute.connect.core.utils.TimeUtils;
import com.ute.connect.databinding.FragmentPostDetailBinding;
import com.ute.connect.feature.social.viewmodel.PostDetailViewModel;

public class PostDetailFragment extends Fragment implements CommentAdapter.CommentInteractionListener {

    private FragmentPostDetailBinding binding;
    private PostDetailViewModel viewModel;
    private CommentAdapter commentAdapter;

    private String postId = "post_seed_01";
    private String selectedParentCommentId = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentPostDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getArguments() != null) {
            String argId = getArguments().getString("postId");
            if (argId != null && !argId.trim().isEmpty()) {
                postId = argId;
            }
        }

        viewModel = new ViewModelProvider(this).get(PostDetailViewModel.class);
        commentAdapter = new CommentAdapter(this);
        commentAdapter.setCurrentUid(SessionManager.getCurrentUid());

        binding.recyclerViewComments.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerViewComments.setAdapter(commentAdapter);

        // Toolbar navigation
        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        // Swipe refresh
        binding.swipeRefreshLayout.setOnRefreshListener(() -> viewModel.loadPostAndComments(postId));

        // Reply banner cancel
        binding.btnCancelReply.setOnClickListener(v -> clearReplyTarget());

        // Send comment button
        binding.btnSendComment.setOnClickListener(v -> handleSendComment());

        observeViewModel();

        // Load data
        viewModel.loadPostAndComments(postId);
    }

    private void observeViewModel() {
        viewModel.getPost().observe(getViewLifecycleOwner(), this::bindPostHeader);
        viewModel.getUserVote().observe(getViewLifecycleOwner(), this::updateVoteUi);
        viewModel.getIsSaved().observe(getViewLifecycleOwner(), this::updateSaveUi);

        viewModel.getComments().observe(getViewLifecycleOwner(), comments -> {
            if (comments != null && !comments.isEmpty()) {
                binding.recyclerViewComments.setVisibility(View.VISIBLE);
                binding.tvEmptyComments.setVisibility(View.GONE);
                commentAdapter.submitList(comments);
                binding.tvCommentsTitle.setText(getString(R.string.title_comments) + " (" + comments.size() + ")");
            } else {
                binding.recyclerViewComments.setVisibility(View.GONE);
                binding.tvEmptyComments.setVisibility(View.VISIBLE);
                binding.tvCommentsTitle.setText(getString(R.string.title_comments) + " (0)");
            }
        });

        viewModel.getIsLoading().observe(getViewLifecycleOwner(), isLoading -> {
            binding.swipeRefreshLayout.setRefreshing(isLoading);
        });

        viewModel.getStatusMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
                viewModel.clearStatusMessage();
            }
        });

        viewModel.getError().observe(getViewLifecycleOwner(), errorMsg -> {
            if (errorMsg != null && !errorMsg.isEmpty()) {
                Toast.makeText(requireContext(), errorMsg, Toast.LENGTH_SHORT).show();
                viewModel.clearError();
            }
        });

        viewModel.getIsPostDeleted().observe(getViewLifecycleOwner(), isDeleted -> {
            if (Boolean.TRUE.equals(isDeleted) && getView() != null) {
                Navigation.findNavController(getView()).navigateUp();
            }
        });
    }

    private void bindPostHeader(Post post) {
        if (post == null) return;

        String slug = post.getCommunitySlug() != null ? post.getCommunitySlug() : "ute";
        String avatarChar = !slug.isEmpty() ? slug.substring(0, 1).toUpperCase() : "U";
        binding.postCard.tvCommunityAvatar.setText(avatarChar);

        String timeAgo = TimeUtils.formatRelativeTime(post.getCreatedAt());
        binding.postCard.tvPostMeta.setText("c/" + slug + " · " + timeAgo);

        binding.postCard.tvPostTitle.setMaxLines(Integer.MAX_VALUE);
        binding.postCard.tvPostTitle.setEllipsize(null);
        binding.postCard.tvPostTitle.setText(post.getTitle() != null ? post.getTitle() : "");

        binding.postCard.tvPostExcerpt.setMaxLines(Integer.MAX_VALUE);
        binding.postCard.tvPostExcerpt.setEllipsize(null);
        binding.postCard.tvPostExcerpt.setText(post.getContent() != null ? post.getContent() : "");
        binding.postCard.tvUpvoteCount.setText(String.valueOf(post.getUpvoteCount()));
        binding.postCard.tvCommentCount.setText(String.valueOf(post.getCommentCount()));

        // Tag pill
        if (post.getTags() != null && !post.getTags().isEmpty()) {
            String primaryTag = post.getTags().get(0);
            binding.postCard.tvPrimaryTag.setVisibility(View.VISIBLE);
            binding.postCard.tvPrimaryTag.setText("# " + primaryTag);
            binding.postCard.tvPrimaryTag.setOnClickListener(v -> {
                Bundle args = new Bundle();
                args.putString("tagSlug", primaryTag);
                Navigation.findNavController(requireView()).navigate(R.id.action_postDetail_to_tagDetail, args);
            });
        } else {
            binding.postCard.tvPrimaryTag.setVisibility(View.GONE);
        }

        // Image
        if (post.getImageUrl() != null && !post.getImageUrl().trim().isEmpty()) {
            binding.postCard.ivPostImage.setVisibility(View.VISIBLE);
            Glide.with(this).load(post.getImageUrl()).centerCrop().into(binding.postCard.ivPostImage);
        } else {
            binding.postCard.ivPostImage.setVisibility(View.GONE);
        }

        // Click handlers on header post card
        String currentUid = SessionManager.getCurrentUid();
        binding.postCard.tvPostMeta.setOnClickListener(v -> openCommunityDetail(slug));
        binding.postCard.tvCommunityAvatar.setOnClickListener(v -> openCommunityDetail(slug));
        
        binding.postCard.btnOptions.setVisibility(View.VISIBLE);
        binding.postCard.btnOptions.setOnClickListener(this::showOptionsMenu);
        
        binding.postCard.btnUpvote.setOnClickListener(v ->
                viewModel.upvotePost(postId, currentUid)
        );
        binding.postCard.btnDownvote.setOnClickListener(v ->
                viewModel.downvotePost(postId, currentUid)
        );
        binding.postCard.btnSave.setOnClickListener(v ->
                viewModel.toggleSavePost(postId, currentUid)
        );
    }

    private void updateVoteUi(@Nullable Integer voteStateObj) {
        int voteState = voteStateObj != null ? voteStateObj : 0;
        int primaryColor = ContextCompat.getColor(requireContext(), R.color.ute_primary);
        int secondaryColor = ContextCompat.getColor(requireContext(), R.color.ute_text_secondary);
        int dangerColor = ContextCompat.getColor(requireContext(), R.color.ute_danger);

        binding.postCard.ivUpvote.setColorFilter(voteState == 1 ? primaryColor : secondaryColor);
        binding.postCard.tvUpvoteCount.setTextColor(voteState == 1 ? primaryColor : secondaryColor);
        binding.postCard.btnDownvote.setColorFilter(voteState == -1 ? dangerColor : secondaryColor);
    }

    private void updateSaveUi(@Nullable Boolean isSavedObj) {
        boolean isSaved = Boolean.TRUE.equals(isSavedObj);
        int primaryColor = ContextCompat.getColor(requireContext(), R.color.ute_primary);
        int secondaryColor = ContextCompat.getColor(requireContext(), R.color.ute_text_secondary);

        binding.postCard.ivSave.setImageResource(isSaved ? R.drawable.ic_bookmark_filled : R.drawable.ic_bookmark);
        binding.postCard.ivSave.setColorFilter(isSaved ? primaryColor : secondaryColor);
        binding.postCard.tvSaveLabel.setText(isSaved ? R.string.action_saved : R.string.action_save);
        binding.postCard.tvSaveLabel.setTextColor(isSaved ? primaryColor : secondaryColor);
    }

    private void openCommunityDetail(String slug) {
        Bundle args = new Bundle();
        args.putString("communitySlug", slug);
        Navigation.findNavController(requireView()).navigate(R.id.action_postDetail_to_communityDetail, args);
    }

    private void handleSendComment() {
        String content = binding.etCommentInput.getText() != null ? binding.etCommentInput.getText().toString().trim() : "";
        if (content.isEmpty()) {
            Toast.makeText(requireContext(), "Vui lòng nhập nội dung bình luận", Toast.LENGTH_SHORT).show();
            return;
        }

        String uid = SessionManager.getCurrentUid();
        String name = SessionManager.getCurrentDisplayName();

        viewModel.sendComment(postId, uid, name, content, selectedParentCommentId);

        // Reset input field and reply target
        binding.etCommentInput.setText("");
        clearReplyTarget();
    }

    private void showOptionsMenu(View anchor) {
        PopupMenu popup = new PopupMenu(requireContext(), anchor);
        
        // Kiểm tra xem user hiện tại có phải chủ bài viết hay không
        String currentUid = SessionManager.getCurrentUid();
        boolean isOwner = viewModel.getPost().getValue() != null && 
                          currentUid.equals(viewModel.getPost().getValue().getAuthorId());

        if (isOwner) {
            popup.getMenu().add("Sửa bài viết");
            popup.getMenu().add("Xóa bài viết");
        }
        
        popup.getMenu().add("Chia sẻ bài viết");
        
        if (!isOwner) {
            popup.getMenu().add("Báo cáo vi phạm");
        }

        popup.setOnMenuItemClickListener(item -> {
            if (item.getTitle() != null && "Sửa bài viết".equals(item.getTitle().toString())) {
                Bundle args = new Bundle();
                args.putString("editPostId", postId);
                Navigation.findNavController(requireView()).navigate(R.id.action_postDetail_to_editPost, args);
                return true;
            } else if (item.getTitle() != null && "Xóa bài viết".equals(item.getTitle().toString())) {
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle(R.string.dialog_delete_post_title)
                        .setMessage(R.string.dialog_delete_post_message)
                        .setNegativeButton(R.string.action_cancel, null)
                        .setPositiveButton(R.string.action_delete, (dialog, which) -> viewModel.deletePost(postId))
                        .show();
                return true;
            }
            Toast.makeText(requireContext(), item.getTitle(), Toast.LENGTH_SHORT).show();
            return true;
        });
        popup.show();
    }

    private void clearReplyTarget() {
        selectedParentCommentId = null;
        binding.layoutReplyBanner.setVisibility(View.GONE);
    }

    @Override
    public void onReplyClick(@NonNull Comment comment) {
        selectedParentCommentId = comment.getId();
        String name = comment.getAuthorName() != null ? comment.getAuthorName() : "Sinh viên UTE";
        binding.tvReplyTarget.setText(getString(R.string.replying_to, "@" + name));
        binding.layoutReplyBanner.setVisibility(View.VISIBLE);
        binding.etCommentInput.requestFocus();
    }

    @Override
    public void onUpvoteCommentClick(@NonNull Comment comment) {
        if (comment.getId() != null) {
            viewModel.toggleUpvoteComment(postId, comment.getId(), SessionManager.getCurrentUid());
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
