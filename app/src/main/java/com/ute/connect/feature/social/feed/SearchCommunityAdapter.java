package com.ute.connect.feature.social.feed;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.ute.connect.core.model.Community;
import com.ute.connect.databinding.ItemSearchCommunityBinding;

import java.util.ArrayList;
import java.util.List;

public class SearchCommunityAdapter extends RecyclerView.Adapter<SearchCommunityAdapter.CommunityViewHolder> {

    public interface OnCommunityResultClickListener {
        void onCommunityResultClick(@NonNull Community community);
    }

    private final List<Community> items = new ArrayList<>();
    private final OnCommunityResultClickListener listener;

    public SearchCommunityAdapter(@NonNull OnCommunityResultClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Community> communities) {
        items.clear();
        if (communities != null) {
            items.addAll(communities);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CommunityViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemSearchCommunityBinding binding = ItemSearchCommunityBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new CommunityViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull CommunityViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class CommunityViewHolder extends RecyclerView.ViewHolder {
        private final ItemSearchCommunityBinding binding;

        CommunityViewHolder(ItemSearchCommunityBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Community community) {
            binding.tvCommunityIcon.setText(community.getIconEmoji() != null ? community.getIconEmoji() : "💬");
            binding.tvCommunityName.setText(community.getName() != null ? community.getName() : "");
            binding.tvCommunityDesc.setText(community.getDescription() != null ? community.getDescription() : "");
            binding.getRoot().setOnClickListener(v -> listener.onCommunityResultClick(community));
        }
    }
}
