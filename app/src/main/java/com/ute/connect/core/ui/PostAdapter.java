package com.ute.connect.core.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.ute.connect.R;
import com.ute.connect.core.model.Post;
import com.ute.connect.core.utils.TimeUtils;
import com.ute.connect.databinding.ItemPostCardBinding;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * [BASE - SHARED] Reusable Post card adapter matching Figma UTE-Connect design.
 * Reused across 5 screens: HomeFeed (07), CommunityDetail (10), TagDetail (11),
 * Profile (15), and SavedPosts (17).
 */
public class PostAdapter extends RecyclerView.Adapter<PostAdapter.PostViewHolder> {

    public interface PostInteractionListener {
        void onPostClick(@NonNull Post post);
        void onUpvoteClick(@NonNull Post post);
        void onDownvoteClick(@NonNull Post post);
        void onSaveClick(@NonNull Post post);
        void onTagClick(@NonNull String tagSlug);
        void onCommunityClick(@NonNull String communitySlug);
    }

    private final List<Post> items = new ArrayList<>();
    private final Set<String> savedPostIds = new HashSet<>();
    private final Map<String, Integer> userVotes = new HashMap<>(); // postId -> 1 | -1 | 0
    private final PostInteractionListener listener;

    public PostAdapter(@NonNull PostInteractionListener listener) {
        this.listener = listener;
    }

    public static void bindVoteCounts(ItemPostCardBinding card, Post post) {
        Long downvotes = post.getDownvoteCount();
        card.tvDownvoteCount.setText(downvotes == null ? "–" : String.valueOf(downvotes));
        card.tvUpvoteCount.setText(downvotes == null ? "–" :
                String.valueOf(Math.max(0L, post.getUpvoteCount() + downvotes)));
    }

    public void submitList(List<Post> posts) {
        items.clear();
        if (posts != null) {
            items.addAll(posts);
        }
        notifyDataSetChanged();
    }

    public void setSavedPostIds(Set<String> ids) {
        savedPostIds.clear();
        if (ids != null) {
            savedPostIds.addAll(ids);
        }
        notifyDataSetChanged();
    }

    public void setUserVotes(Map<String, Integer> votes) {
        userVotes.clear();
        if (votes != null) {
            userVotes.putAll(votes);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PostViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemPostCardBinding binding = ItemPostCardBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new PostViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull PostViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class PostViewHolder extends RecyclerView.ViewHolder {
        private final ItemPostCardBinding binding;

        PostViewHolder(ItemPostCardBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Post post) {
            String slug = post.getCommunitySlug() != null ? post.getCommunitySlug() : "ute";
            String avatarChar = !slug.isEmpty() ? slug.substring(0, 1).toUpperCase() : "U";
            binding.tvCommunityAvatar.setText(avatarChar);

            String timeAgo = TimeUtils.formatRelativeTime(post.getCreatedAt());
            binding.tvPostMeta.setText("c/" + slug + " · " + timeAgo);

            binding.tvPostTitle.setText(post.getTitle() != null ? post.getTitle() : "");
            binding.tvPostExcerpt.setText(post.getContent() != null ? post.getContent() : "");
            bindVoteCounts(binding, post);
            binding.tvCommentCount.setText(String.valueOf(post.getCommentCount()));

            // Primary tag pill
            if (post.getTags() != null && !post.getTags().isEmpty()) {
                String primaryTag = post.getTags().get(0);
                binding.tvPrimaryTag.setVisibility(View.VISIBLE);
                binding.tvPrimaryTag.setText("# " + primaryTag);
                binding.tvPrimaryTag.setOnClickListener(v -> listener.onTagClick(primaryTag));
            } else {
                binding.tvPrimaryTag.setVisibility(View.GONE);
            }

            // Optional attached image
            if (post.getImageUrl() != null && !post.getImageUrl().trim().isEmpty()) {
                binding.ivPostImage.setVisibility(View.VISIBLE);
                Glide.with(binding.ivPostImage.getContext())
                        .load(post.getImageUrl())
                        .centerCrop()
                        .into(binding.ivPostImage);
            } else {
                binding.ivPostImage.setVisibility(View.GONE);
            }

            // Vote highlight
            int voteState = post.getId() != null && userVotes.containsKey(post.getId())
                    ? userVotes.get(post.getId()) : 0;
            int primaryColor = ContextCompat.getColor(binding.getRoot().getContext(), R.color.ute_primary);
            int secondaryColor = ContextCompat.getColor(binding.getRoot().getContext(), R.color.ute_text_secondary);
            int dangerColor = ContextCompat.getColor(binding.getRoot().getContext(), R.color.ute_danger);

            binding.ivUpvote.setColorFilter(voteState == 1 ? primaryColor : secondaryColor);
            binding.tvUpvoteCount.setTextColor(voteState == 1 ? primaryColor : secondaryColor);
            binding.tvDownvoteCount.setTextColor(voteState == -1 ? dangerColor : secondaryColor);
            binding.ivDownvote.setColorFilter(voteState == -1 ? dangerColor : secondaryColor);

            // Saved highlight
            boolean isSaved = post.getId() != null && savedPostIds.contains(post.getId());
            binding.ivSave.setImageResource(isSaved ? R.drawable.ic_bookmark_filled : R.drawable.ic_bookmark);
            binding.tvSaveLabel.setText(isSaved ? R.string.action_saved : R.string.action_save);
            binding.tvSaveLabel.setTextColor(isSaved ? primaryColor : secondaryColor);

            // Click listeners
            binding.getRoot().setOnClickListener(v -> listener.onPostClick(post));
            binding.tvPostMeta.setOnClickListener(v -> listener.onCommunityClick(slug));
            binding.tvCommunityAvatar.setOnClickListener(v -> listener.onCommunityClick(slug));
            binding.btnUpvote.setOnClickListener(v -> listener.onUpvoteClick(post));
            binding.btnDownvote.setOnClickListener(v -> listener.onDownvoteClick(post));
            binding.btnComment.setOnClickListener(v -> listener.onPostClick(post));
            binding.btnSave.setOnClickListener(v -> listener.onSaveClick(post));
        }
    }
}
