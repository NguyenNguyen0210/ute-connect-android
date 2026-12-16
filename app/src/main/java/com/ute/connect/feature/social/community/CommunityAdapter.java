package com.ute.connect.feature.social.community;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.Filter;
import android.widget.Filterable;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.ute.connect.R;
import com.ute.connect.core.model.Community;
import com.ute.connect.databinding.ItemCommunityBinding;

import java.util.ArrayList;
import java.util.List;

public class CommunityAdapter extends RecyclerView.Adapter<CommunityAdapter.CommunityViewHolder> implements Filterable {

    public interface CommunityInteractionListener {
        void onCommunityClick(@NonNull Community community);
        void onJoinClick(@NonNull Community community);
    }

    private final List<Community> itemsAll = new ArrayList<>();
    private final List<Community> itemsFiltered = new ArrayList<>();
    private final List<String> joinedSlugs = new ArrayList<>();
    private final CommunityInteractionListener listener;

    public CommunityAdapter(@NonNull CommunityInteractionListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Community> communities) {
        itemsAll.clear();
        itemsFiltered.clear();
        if (communities != null) {
            itemsAll.addAll(communities);
            itemsFiltered.addAll(communities);
        }
        notifyDataSetChanged();
    }

    public void setJoinedSlugs(List<String> slugs) {
        joinedSlugs.clear();
        if (slugs != null) {
            joinedSlugs.addAll(slugs);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CommunityViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCommunityBinding binding = ItemCommunityBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new CommunityViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull CommunityViewHolder holder, int position) {
        holder.bind(itemsFiltered.get(position));
    }

    @Override
    public int getItemCount() {
        return itemsFiltered.size();
    }

    @Override
    public Filter getFilter() {
        return new Filter() {
            @Override
            protected FilterResults performFiltering(CharSequence constraint) {
                String query = constraint != null ? constraint.toString().toLowerCase().trim() : "";
                List<Community> filtered = new ArrayList<>();

                if (query.isEmpty()) {
                    filtered.addAll(itemsAll);
                } else {
                    for (Community c : itemsAll) {
                        String name = c.getName() != null ? c.getName().toLowerCase() : "";
                        String desc = c.getDescription() != null ? c.getDescription().toLowerCase() : "";
                        if (name.contains(query) || desc.contains(query)) {
                            filtered.add(c);
                        }
                    }
                }

                FilterResults results = new FilterResults();
                results.values = filtered;
                return results;
            }

            @Override
            @SuppressWarnings("unchecked")
            protected void publishResults(CharSequence constraint, FilterResults results) {
                itemsFiltered.clear();
                if (results.values != null) {
                    itemsFiltered.addAll((List<Community>) results.values);
                }
                notifyDataSetChanged();
            }
        };
    }

    class CommunityViewHolder extends RecyclerView.ViewHolder {
        private final ItemCommunityBinding binding;

        CommunityViewHolder(ItemCommunityBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Community community) {
            binding.tvCommunityIcon.setText(community.getIconEmoji() != null ? community.getIconEmoji() : "💬");
            binding.tvCommunityName.setText(community.getName() != null ? community.getName() : "");

            String membersStr = (community.getMemberCount() / 1000.0 >= 1.0)
                    ? String.format("%.1fk", community.getMemberCount() / 1000.0)
                    : String.valueOf(community.getMemberCount());

            binding.tvCommunityDesc.setText(
                    binding.getRoot().getContext().getString(R.string.format_community_members_active, membersStr)
            );

            boolean isJoined = joinedSlugs.contains(community.getSlug());
            if (isJoined) {
                binding.btnJoin.setText(R.string.action_joined);
                binding.btnJoin.setBackgroundTintList(ContextCompat.getColorStateList(binding.getRoot().getContext(), R.color.ute_primary_soft));
                binding.btnJoin.setTextColor(ContextCompat.getColor(binding.getRoot().getContext(), R.color.ute_primary));
            } else {
                binding.btnJoin.setText(R.string.action_join);
                binding.btnJoin.setBackgroundTintList(ContextCompat.getColorStateList(binding.getRoot().getContext(), R.color.ute_primary));
                binding.btnJoin.setTextColor(ContextCompat.getColor(binding.getRoot().getContext(), R.color.ute_white));
            }

            binding.getRoot().setOnClickListener(v -> listener.onCommunityClick(community));
            binding.btnJoin.setOnClickListener(v -> listener.onJoinClick(community));
        }
    }
}
