package com.ute.connect.feature.social.feed;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.ute.connect.R;
import com.ute.connect.core.model.Tag;
import com.ute.connect.databinding.ItemSearchTagBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SearchTagAdapter extends RecyclerView.Adapter<SearchTagAdapter.TagViewHolder> {

    public interface OnTagResultClickListener {
        void onTagResultClick(@NonNull Tag tag);
    }

    private final List<Tag> items = new ArrayList<>();
    private final OnTagResultClickListener listener;

    public SearchTagAdapter(@NonNull OnTagResultClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Tag> tags) {
        items.clear();
        if (tags != null) {
            items.addAll(tags);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TagViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemSearchTagBinding binding = ItemSearchTagBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new TagViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull TagViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class TagViewHolder extends RecyclerView.ViewHolder {
        private final ItemSearchTagBinding binding;

        TagViewHolder(ItemSearchTagBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Tag tag) {
            String code = (tag.getCode() != null && !tag.getCode().trim().isEmpty())
                    ? tag.getCode().trim()
                    : (tag.getSlug() != null ? tag.getSlug().toUpperCase(Locale.ROOT) : "");
            binding.tvTagCode.setText("# " + code);

            boolean isCourse = tag.isCourseTag() || tag.isVerified();
            binding.tvTagCourseBadge.setVisibility(isCourse ? View.VISIBLE : View.GONE);

            String title = tag.getTitle() != null ? tag.getTitle().trim() : "";
            if (!title.isEmpty()) {
                binding.tvTagTitle.setText(title);
                binding.tvTagTitle.setVisibility(View.VISIBLE);
            } else {
                binding.tvTagTitle.setVisibility(View.GONE);
            }

            binding.tvTagPostCount.setText(
                    binding.getRoot().getContext().getString(R.string.format_tag_result_count, tag.getPostCount())
            );

            binding.getRoot().setOnClickListener(v -> listener.onTagResultClick(tag));
        }
    }
}
