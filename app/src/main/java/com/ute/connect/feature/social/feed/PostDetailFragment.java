package com.ute.connect.feature.social.feed;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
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
import com.ute.connect.core.ui.PostAdapter;
import com.ute.connect.core.model.Comment;
import com.ute.connect.core.model.Post;
import com.ute.connect.core.session.SessionManager;
import com.ute.connect.core.ui.CommentAdapter;
import com.ute.connect.core.utils.TimeUtils;
import com.ute.connect.databinding.FragmentPostDetailBinding;
import com.ute.connect.feature.social.viewmodel.PostDetailViewModel;

public class PostDetailFragment extends Fragment implements CommentAdapter.CommentInteractionListener {

    private static final int MENU_EDIT_POST = 1;
    private static final int MENU_DELETE_POST = 2;
    private static final int MENU_SHARE_POST = 3;
    private static final int MENU_REPORT_POST = 4;

    private FragmentPostDetailBinding binding;
    private PostDetailViewModel viewModel;
    private CommentAdapter commentAdapter;

    private String postId = "";
    private String selectedParentCommentId = null;
    private boolean isReporting = false;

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
                postId = argId.trim();
            }
        }

        viewModel = new ViewModelProvider(this).get(PostDetailViewModel.class);
        commentAdapter = new CommentAdapter(this);
        commentAdapter.setCurrentUid(SessionManager.getCurrentUid());

        binding.recyclerViewComments.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerViewComments.setAdapter(commentAdapter);

        // Toolbar navigation
        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        binding.postCard.btnOptions.setVisibility(View.GONE);
        binding.postCard.btnOptions.setEnabled(false);

        // Swipe refresh
        binding.swipeRefreshLayout.setOnRefreshListener(() -> {
            if (!postId.isEmpty()) {
                viewModel.loadPostAndComments(postId);
            } else {
                binding.swipeRefreshLayout.setRefreshing(false);
            }
        });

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

        viewModel.getIsReporting().observe(getViewLifecycleOwner(), reporting -> {
            isReporting = Boolean.TRUE.equals(reporting);
        });

        viewModel.getReportSubmitted().observe(getViewLifecycleOwner(), submitted -> {
            if (Boolean.TRUE.equals(submitted)) {
                viewModel.consumeReportSubmitted();
            }
        });

        viewModel.getPostNotFound().observe(getViewLifecycleOwner(), notFound -> {
            if (binding == null) return;
            boolean missing = Boolean.TRUE.equals(notFound);
            binding.tvPostNotFound.setVisibility(missing ? View.VISIBLE : View.GONE);
            binding.postCard.getRoot().setVisibility(missing ? View.GONE : View.VISIBLE);
            binding.tvCommentsTitle.setVisibility(missing ? View.GONE : View.VISIBLE);
            binding.layoutBottomInput.setVisibility(missing ? View.GONE : View.VISIBLE);
            if (missing) {
                binding.recyclerViewComments.setVisibility(View.GONE);
                binding.tvEmptyComments.setVisibility(View.GONE);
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
        PostAdapter.bindVoteCounts(binding.postCard, post);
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
        binding.postCard.btnOptions.setEnabled(true);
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
        binding.postCard.tvDownvoteCount.setTextColor(voteState == -1 ? dangerColor : secondaryColor);
        binding.postCard.ivDownvote.setColorFilter(voteState == -1 ? dangerColor : secondaryColor);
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
        if (postId.isEmpty()) return;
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
        Post currentPost = viewModel.getPost().getValue();
        if (currentPost == null) {
            return;
        }
        PopupMenu popup = new PopupMenu(requireContext(), anchor);
        String currentUid = SessionManager.getCurrentUid();
        boolean isOwner = PostDetailHelper.canEditOrDelete(currentUid, currentPost.getAuthorId());

        if (isOwner) {
            popup.getMenu().add(Menu.NONE, MENU_EDIT_POST, 0, R.string.menu_edit_post);
            popup.getMenu().add(Menu.NONE, MENU_DELETE_POST, 1, R.string.menu_delete_post);
        }

        popup.getMenu().add(Menu.NONE, MENU_SHARE_POST, 2, R.string.menu_share_post);

        if (PostDetailHelper.canReport(currentUid, currentPost.getAuthorId())) {
            popup.getMenu().add(Menu.NONE, MENU_REPORT_POST, 3, R.string.menu_report_post);
        }

        popup.setOnMenuItemClickListener(item -> {
            int itemId = item.getItemId();
            if (itemId == MENU_EDIT_POST) {
                Bundle args = new Bundle();
                args.putString("editPostId", postId);
                Navigation.findNavController(requireView()).navigate(R.id.action_postDetail_to_editPost, args);
                return true;
            } else if (itemId == MENU_DELETE_POST) {
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle(R.string.dialog_delete_post_title)
                        .setMessage(R.string.dialog_delete_post_message)
                        .setNegativeButton(R.string.action_cancel, null)
                        .setPositiveButton(R.string.action_delete, (dialog, which) -> viewModel.deletePost(postId))
                        .show();
                return true;
            } else if (itemId == MENU_SHARE_POST) {
                sharePost(currentPost);
                return true;
            } else if (itemId == MENU_REPORT_POST) {
                showReportDialog(currentPost);
                return true;
            }
            return false;
        });
        popup.show();
    }

    private void sharePost(@NonNull Post post) {
        Intent sendIntent = new Intent(Intent.ACTION_SEND);
        sendIntent.setType("text/plain");
        if (post.getTitle() != null && !post.getTitle().trim().isEmpty()) {
            sendIntent.putExtra(Intent.EXTRA_SUBJECT, post.getTitle().trim());
        }
        sendIntent.putExtra(Intent.EXTRA_TEXT, PostDetailHelper.buildShareText(post));
        try {
            startActivity(Intent.createChooser(sendIntent, getString(R.string.share_post_chooser_title)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(requireContext(), R.string.msg_share_no_app, Toast.LENGTH_SHORT).show();
        }
    }

    private void showReportDialog(@NonNull Post post) {
        if (isReporting) {
            Toast.makeText(requireContext(), R.string.msg_report_submitting, Toast.LENGTH_SHORT).show();
            return;
        }
        if (!PostDetailHelper.canReport(SessionManager.getCurrentUid(), post.getAuthorId())) {
            Toast.makeText(requireContext(), R.string.msg_report_own_post_forbidden, Toast.LENGTH_SHORT).show();
            return;
        }
        String[] reasons = getResources().getStringArray(R.array.report_post_reasons);
        if (reasons.length == 0) {
            return;
        }
        final int[] selectedIndex = {0};
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_report_post_title)
                .setSingleChoiceItems(reasons, 0, (dialog, which) -> selectedIndex[0] = which)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_submit_report, (dialog, which) -> {
                    String reason = reasons[selectedIndex[0]];
                    viewModel.reportPost(postId, reason);
                })
                .show();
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
