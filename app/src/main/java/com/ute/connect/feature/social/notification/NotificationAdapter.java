package com.ute.connect.feature.social.notification;

import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.ute.connect.R;
import com.ute.connect.core.model.NotificationItem;
import com.ute.connect.core.utils.TimeUtils;
import com.ute.connect.databinding.ItemNotificationBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.NotificationViewHolder> {

    public interface OnNotificationClickListener {
        void onNotificationClick(@NonNull NotificationItem item);
    }

    private final List<NotificationItem> items = new ArrayList<>();
    private final OnNotificationClickListener listener;

    public NotificationAdapter(@NonNull OnNotificationClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<NotificationItem> notifications) {
        items.clear();
        if (notifications != null) {
            items.addAll(notifications);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public NotificationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemNotificationBinding binding = ItemNotificationBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new NotificationViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull NotificationViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class NotificationViewHolder extends RecyclerView.ViewHolder {
        private final ItemNotificationBinding binding;

        NotificationViewHolder(ItemNotificationBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(NotificationItem item) {
            binding.tvNotificationMessage.setText(item.getMessage() != null ? item.getMessage() : "");
            binding.tvNotificationMessage.setTypeface(
                    null,
                    item.isRead() ? Typeface.NORMAL : Typeface.BOLD
            );

            binding.tvNotificationTime.setText(TimeUtils.formatRelativeTime(item.getCreatedAt()));
            binding.viewUnreadDot.setVisibility(item.isRead() ? View.GONE : View.VISIBLE);

            binding.ivNotificationTypeIcon.setImageResource(resolveTypeIcon(item.getType()));

            binding.getRoot().setOnClickListener(v -> listener.onNotificationClick(item));
        }

        private int resolveTypeIcon(String type) {
            if (type == null) return R.drawable.ic_notifications;
            String normalized = type.trim().toUpperCase(Locale.ROOT);
            switch (normalized) {
                case "COMMENT":
                case "REPLY":
                    return R.drawable.ic_comment;
                case "UPVOTE":
                    return R.drawable.ic_upvote;
                case "COMMUNITY":
                    return R.drawable.ic_community;
                default:
                    return R.drawable.ic_notifications;
            }
        }
    }
}
