package com.ute.connect.feature.account.settings;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.ute.connect.R;
import com.ute.connect.core.model.UserSession;
import com.ute.connect.core.utils.TimeUtils;
import com.ute.connect.databinding.ItemSessionBinding;

import java.util.ArrayList;
import java.util.List;

/**
 * [TV1] Adapter for active device sessions in Security Screen (19).
 */
public class SessionAdapter extends RecyclerView.Adapter<SessionAdapter.SessionViewHolder> {

    public interface OnRevokeClickListener {
        void onRevokeClick(@NonNull UserSession session);
    }

    private final List<UserSession> items = new ArrayList<>();
    private final OnRevokeClickListener listener;

    public SessionAdapter(@NonNull OnRevokeClickListener listener) {
        this.listener = listener;
    }

    public void submitList(@NonNull List<UserSession> sessions) {
        items.clear();
        items.addAll(sessions);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public SessionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemSessionBinding binding = ItemSessionBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new SessionViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull SessionViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class SessionViewHolder extends RecyclerView.ViewHolder {
        private final ItemSessionBinding binding;

        SessionViewHolder(ItemSessionBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(UserSession session) {
            String device = session.getDeviceName() != null && !session.getDeviceName().isEmpty()
                    ? session.getDeviceName() : "Thiết bị Android";
            String platform = session.getPlatform() != null ? session.getPlatform() : "Android";
            String relative = TimeUtils.formatRelativeTime(session.getLastActiveAt());

            binding.tvDeviceName.setText(device);
            binding.tvSessionMeta.setText(platform + " · " + relative);
            binding.tvCurrentBadge.setVisibility(session.isCurrent() ? View.VISIBLE : View.GONE);
            binding.btnRevoke.setText(session.isCurrent()
                    ? R.string.tv1_security_session_revoke
                    : R.string.tv1_security_session_remove_record);
            binding.btnRevoke.setOnClickListener(v -> listener.onRevokeClick(session));
        }
    }
}
