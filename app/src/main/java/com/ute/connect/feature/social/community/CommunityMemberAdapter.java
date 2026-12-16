package com.ute.connect.feature.social.community;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.ute.connect.core.utils.TimeUtils;
import com.ute.connect.databinding.ItemCommunityMemberBinding;

import java.util.ArrayList;
import java.util.List;

public class CommunityMemberAdapter extends RecyclerView.Adapter<CommunityMemberAdapter.MemberViewHolder> {

    private final List<CommunityMember> items = new ArrayList<>();

    public void submitList(List<CommunityMember> members) {
        items.clear();
        if (members != null) {
            items.addAll(members);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MemberViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCommunityMemberBinding binding = ItemCommunityMemberBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new MemberViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull MemberViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class MemberViewHolder extends RecyclerView.ViewHolder {
        private final ItemCommunityMemberBinding binding;

        MemberViewHolder(ItemCommunityMemberBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(CommunityMember member) {
            String name = (member.getDisplayName() != null && !member.getDisplayName().trim().isEmpty())
                    ? member.getDisplayName().trim() : "Sinh viên UTE";
            binding.tvMemberName.setText(name);
            binding.tvMemberAvatar.setText(name.substring(0, 1).toUpperCase());

            String faculty = member.getFaculty() != null ? member.getFaculty().trim() : "";
            String joinedTime = member.getJoinedAt() != null
                    ? "Tham gia " + TimeUtils.formatRelativeTime(member.getJoinedAt())
                    : "Thành viên UTE";

            if (!faculty.isEmpty()) {
                binding.tvMemberMeta.setText(faculty + " · " + joinedTime);
            } else {
                binding.tvMemberMeta.setText(joinedTime);
            }
        }
    }
}
