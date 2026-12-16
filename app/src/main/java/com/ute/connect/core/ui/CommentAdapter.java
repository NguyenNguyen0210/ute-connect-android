package com.ute.connect.core.ui;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.ute.connect.R;
import com.ute.connect.core.model.Comment;
import com.ute.connect.core.utils.TimeUtils;
import com.ute.connect.databinding.ItemCommentBinding;

import java.util.ArrayList;
import java.util.List;

public class CommentAdapter extends RecyclerView.Adapter<CommentAdapter.CommentViewHolder> {

    public interface CommentInteractionListener {
        void onReplyClick(@NonNull Comment comment);
        void onUpvoteCommentClick(@NonNull Comment comment);
    }

    private final List<Comment> items = new ArrayList<>();
    private final CommentInteractionListener listener;
    private String currentUid;

    public CommentAdapter(@NonNull CommentInteractionListener listener) {
        this.listener = listener;
    }

    public void setCurrentUid(String uid) {
        this.currentUid = uid;
        notifyDataSetChanged();
    }

    public void submitList(List<Comment> comments) {
        items.clear();
        if (comments != null) {
            items.addAll(comments);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CommentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCommentBinding binding = ItemCommentBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new CommentViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull CommentViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class CommentViewHolder extends RecyclerView.ViewHolder {
        private final ItemCommentBinding binding;

        CommentViewHolder(ItemCommentBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Comment comment) {
            String name = comment.getAuthorName() != null ? comment.getAuthorName() : "Sinh viên UTE";
            String timeAgo = TimeUtils.formatRelativeTime(comment.getCreatedAt());
            binding.tvAuthorAndMeta.setText(name + " · " + timeAgo);

            binding.tvCommentContent.setText(comment.getContent() != null ? comment.getContent() : "");
            binding.tvUpvoteCount.setText("↑ " + comment.getUpvoteCount());

            boolean isUpvoted = currentUid != null
                    && comment.getUpvotedBy() != null
                    && comment.getUpvotedBy().contains(currentUid);
            int upvoteColor = ContextCompat.getColor(
                    binding.getRoot().getContext(),
                    isUpvoted ? R.color.ute_primary : R.color.ute_text_secondary
            );
            binding.tvUpvoteCount.setTextColor(upvoteColor);

            // Check if nested reply (parentCommentId != null)
            ViewGroup.LayoutParams lp = binding.layoutCommentContainer.getLayoutParams();
            if (lp instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams marginLp = (ViewGroup.MarginLayoutParams) lp;
                int densityMargin = (int) (binding.getRoot().getContext().getResources().getDisplayMetrics().density * 16);
                if (comment.getParentCommentId() != null && !comment.getParentCommentId().isEmpty()) {
                    marginLp.setMargins(densityMargin * 2, 0, densityMargin, densityMargin / 2);
                } else {
                    marginLp.setMargins(densityMargin, 0, densityMargin, densityMargin / 2);
                }
                binding.layoutCommentContainer.setLayoutParams(marginLp);
            }

            binding.btnReply.setOnClickListener(v -> listener.onReplyClick(comment));
            binding.tvUpvoteCount.setOnClickListener(v -> listener.onUpvoteCommentClick(comment));
        }
    }
}
