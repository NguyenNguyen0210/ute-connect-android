package com.ute.connect.feature.account.auth;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.ute.connect.R;
import com.ute.connect.core.model.Community;
import com.ute.connect.databinding.ItemOnboardingCommunityBinding;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * [TV1] Adapter for suggested communities on Onboarding Screen (06).
 */
public class OnboardingCommunityAdapter
        extends RecyclerView.Adapter<OnboardingCommunityAdapter.CommunityViewHolder> {

    public static final int MAX_SELECTION = 3;

    public interface OnSelectionChangedListener {
        void onSelectionChanged(int selectedCount);
    }

    public interface OnLimitReachedListener {
        void onLimitReached();
    }

    private final List<Community> items = new ArrayList<>();
    private final Set<String> selectedSlugs = new LinkedHashSet<>();
    private OnSelectionChangedListener selectionListener;
    private OnLimitReachedListener limitReachedListener;

    public void setOnSelectionChangedListener(OnSelectionChangedListener listener) {
        this.selectionListener = listener;
    }

    public void setOnLimitReachedListener(OnLimitReachedListener listener) {
        this.limitReachedListener = listener;
    }

    public static boolean canSelectMore(int currentSize, boolean alreadySelected) {
        return alreadySelected || currentSize < MAX_SELECTION;
    }

    public void submitList(@NonNull List<Community> communities) {
        items.clear();
        items.addAll(communities);
        notifyDataSetChanged();
    }

    @NonNull
    public List<String> getSelectedSlugs() {
        return new ArrayList<>(selectedSlugs);
    }

    @NonNull
    @Override
    public CommunityViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemOnboardingCommunityBinding binding = ItemOnboardingCommunityBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new CommunityViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull CommunityViewHolder holder, int position) {
        Community community = items.get(position);
        boolean isSelected = community.getSlug() != null && selectedSlugs.contains(community.getSlug());
        holder.bind(community, isSelected);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class CommunityViewHolder extends RecyclerView.ViewHolder {
        private final ItemOnboardingCommunityBinding binding;

        CommunityViewHolder(ItemOnboardingCommunityBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Community community, boolean isSelected) {
            Context context = binding.getRoot().getContext();
            String emoji = community.getIconEmoji() != null && !community.getIconEmoji().isEmpty()
                    ? community.getIconEmoji() : "\uD83C\uDF93";
            binding.tvIcon.setText(emoji);
            binding.tvName.setText(community.getName());
            binding.tvDescription.setText(community.getDescription());
            binding.tvMemberCount.setText(context.getString(
                    R.string.tv1_onboarding_member_count, community.getMemberCount()));

            if (isSelected) {
                binding.tvSelectBadge.setText(R.string.tv1_onboarding_joined);
                binding.tvSelectBadge.setBackgroundResource(R.drawable.bg_pill_active);
                binding.tvSelectBadge.setTextColor(ContextCompat.getColor(context, R.color.ute_white));
            } else {
                binding.tvSelectBadge.setText(R.string.tv1_onboarding_join);
                binding.tvSelectBadge.setBackgroundResource(R.drawable.bg_pill_soft);
                binding.tvSelectBadge.setTextColor(ContextCompat.getColor(context, R.color.ute_primary));
            }

            binding.getRoot().setOnClickListener(v -> toggleSelection(community.getSlug()));
        }

        private void toggleSelection(String slug) {
            if (slug == null || slug.isEmpty()) {
                return;
            }
            boolean alreadySelected = selectedSlugs.contains(slug);
            if (!canSelectMore(selectedSlugs.size(), alreadySelected)) {
                if (limitReachedListener != null) {
                    limitReachedListener.onLimitReached();
                }
                return;
            }
            if (alreadySelected) {
                selectedSlugs.remove(slug);
            } else {
                selectedSlugs.add(slug);
            }
            int pos = getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                notifyItemChanged(pos);
            }
            if (selectionListener != null) {
                selectionListener.onSelectionChanged(selectedSlugs.size());
            }
        }
    }
}
