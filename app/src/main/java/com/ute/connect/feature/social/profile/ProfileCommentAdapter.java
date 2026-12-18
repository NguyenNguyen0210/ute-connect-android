package com.ute.connect.feature.social.profile;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.ute.connect.core.model.Comment;
import com.ute.connect.core.utils.TimeUtils;
import com.ute.connect.databinding.ItemProfileCommentBinding;

import java.util.ArrayList;
import java.util.List;

public class ProfileCommentAdapter extends RecyclerView.Adapter<ProfileCommentAdapter.CommentViewHolder> {

    public interface OnProfileCommentClickListener {
        void onCommentClick(@NonNull Comment comment);
    }

    private final List<Comment> items = new ArrayList<>();
    private final OnProfileCommentClickListener listener;

    public ProfileCommentAdapter(@NonNull OnProfileCommentClickListener listener) {
        this.listener = listener;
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
        ItemProfileCommentBinding binding = ItemProfileCommentBinding.inflate(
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
        private final ItemProfileCommentBinding binding;

        CommentViewHolder(ItemProfileCommentBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Comment comment) {
            String author = (comment.getAuthorName() != null && !comment.getAuthorName().trim().isEmpty())
                    ? comment.getAuthorName().trim() : "Sinh viên UTE";
            String timeAgo = TimeUtils.formatRelativeTime(comment.getCreatedAt());
            binding.tvCommentMeta.setText(author + " · " + timeAgo);
            binding.tvCommentUpvotes.setText("↑ " + comment.getUpvoteCount());
            binding.tvCommentBody.setText(comment.getContent() != null ? comment.getContent() : "");
            binding.getRoot().setOnClickListener(v -> listener.onCommentClick(comment));
        }
    }
}
