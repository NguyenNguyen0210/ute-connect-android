package com.ute.connect.feature.social.feed;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.ute.connect.databinding.ItemSearchHistoryBinding;

import java.util.ArrayList;
import java.util.List;

public class SearchHistoryAdapter extends RecyclerView.Adapter<SearchHistoryAdapter.HistoryViewHolder> {

    public interface OnHistoryClickListener {
        void onHistoryClick(@NonNull String query);
    }

    private final List<String> items = new ArrayList<>();
    private final OnHistoryClickListener listener;

    public SearchHistoryAdapter(@NonNull OnHistoryClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<String> history) {
        items.clear();
        if (history != null) {
            items.addAll(history);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemSearchHistoryBinding binding = ItemSearchHistoryBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new HistoryViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class HistoryViewHolder extends RecyclerView.ViewHolder {
        private final ItemSearchHistoryBinding binding;

        HistoryViewHolder(ItemSearchHistoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(String query) {
            binding.tvHistoryQuery.setText(query);
            binding.getRoot().setOnClickListener(v -> listener.onHistoryClick(query));
        }
    }
}
