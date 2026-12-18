package com.ute.connect.feature.social.feed;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;

import com.bumptech.glide.Glide;
import com.google.android.material.chip.Chip;
import com.ute.connect.R;
import com.ute.connect.core.model.Community;
import com.ute.connect.core.model.Post;
import com.ute.connect.core.utils.Constants;
import com.ute.connect.databinding.FragmentCreatePostBinding;
import com.ute.connect.feature.social.viewmodel.CreatePostViewModel;

import java.util.ArrayList;
import java.util.List;

public class CreatePostFragment extends Fragment {

    private FragmentCreatePostBinding binding;
    private CreatePostViewModel viewModel;

    private String editPostId = null;
    private String communitySlugArg = "";
    private String selectedCommunitySlug = "";
    private String selectedCommunityName = "";

    private final List<Community> loadedCommunities = new ArrayList<>();
    private final List<String> selectedTags = new ArrayList<>();
    private Uri selectedImageUri = null;
    private String existingImageUrl = "";

    private final List<String> suggestedTags = new ArrayList<>();

    // Photo picker launcher
    private final ActivityResultLauncher<String> photoPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    selectedImageUri = uri;
                    binding.layoutImagePreview.setVisibility(View.VISIBLE);
                    binding.ivPostImage.setImageURI(uri);
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentCreatePostBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getArguments() != null) {
            String argEditId = getArguments().getString("editPostId");
            if (argEditId != null && !argEditId.trim().isEmpty()) {
                editPostId = argEditId;
            }
            String argSlug = getArguments().getString("communitySlug");
            if (argSlug != null && !argSlug.trim().isEmpty()) {
                communitySlugArg = argSlug;
            }
        }

        viewModel = new ViewModelProvider(this).get(CreatePostViewModel.class);

        setupCommunityDropdown();
        setupSuggestedTagChips();
        setupListeners();

        observeViewModel();
        viewModel.loadCommunities();
        viewModel.loadSuggestedTags();

        // Mode Check: Create or Edit
        if (editPostId != null && !editPostId.trim().isEmpty()) {
            binding.tvTitle.setText(R.string.title_edit_post);
            binding.btnSubmit.setText(R.string.action_save_changes);
            binding.tvSelectedCommunity.setEnabled(false);
            binding.tvSelectedCommunity.setAlpha(0.6f);
            viewModel.loadEditPost(editPostId);
        } else {
            binding.tvTitle.setText(R.string.title_create_post);
            binding.btnSubmit.setText(R.string.action_publish);
        }
    }

    private void setupCommunityDropdown() {
        if (selectedCommunityName.isEmpty()) {
            binding.tvSelectedCommunity.setText(R.string.hint_select_community);
        }

        binding.tvSelectedCommunity.setOnClickListener(v -> {
            if (editPostId != null && !editPostId.trim().isEmpty()) {
                return;
            }
            if (loadedCommunities.isEmpty()) {
                Toast.makeText(requireContext(), R.string.msg_loading_communities, Toast.LENGTH_SHORT).show();
                viewModel.loadCommunities();
                return;
            }
            androidx.appcompat.widget.PopupMenu popup = new androidx.appcompat.widget.PopupMenu(requireContext(), v);
            for (int i = 0; i < loadedCommunities.size(); i++) {
                Community c = loadedCommunities.get(i);
                String label = c.getName() != null && !c.getName().trim().isEmpty() ? c.getName().trim() : c.getSlug();
                popup.getMenu().add(0, i, i, label);
            }
            popup.setOnMenuItemClickListener(item -> {
                int idx = item.getItemId();
                if (idx >= 0 && idx < loadedCommunities.size()) {
                    Community chosen = loadedCommunities.get(idx);
                    selectedCommunitySlug = chosen.getSlug() != null ? chosen.getSlug() : "";
                    selectedCommunityName = chosen.getName() != null ? chosen.getName() : selectedCommunitySlug;
                    binding.tvSelectedCommunity.setText(selectedCommunityName);
                }
                return true;
            });
            popup.show();
        });
    }

    private void setupSuggestedTagChips() {
        binding.chipGroupSuggestedTags.removeAllViews();
        for (String tag : suggestedTags) {
            Chip chip = new Chip(requireContext());
            chip.setText("# " + tag);
            chip.setClickable(true);
            chip.setCheckable(false);
            chip.setOnClickListener(v -> addTag(tag));
            binding.chipGroupSuggestedTags.addView(chip);
        }

        ArrayAdapter<String> tagAutoCompleteAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_dropdown_item_1line,
                new ArrayList<>(suggestedTags)
        );
        binding.actvTagInput.setAdapter(tagAutoCompleteAdapter);
        binding.actvTagInput.setThreshold(1);
    }

    private void setupListeners() {
        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        binding.btnAddImage.setOnClickListener(v -> photoPickerLauncher.launch("image/*"));

        binding.btnRemoveImage.setOnClickListener(v -> {
            selectedImageUri = null;
            existingImageUrl = "";
            binding.layoutImagePreview.setVisibility(View.GONE);
        });

        // Add tag on enter or item click
        binding.actvTagInput.setOnItemClickListener((parent, view, position, id) -> {
            String selected = (String) parent.getItemAtPosition(position);
            if (addTag(selected)) {
                binding.actvTagInput.setText("");
            }
        });

        binding.actvTagInput.setOnEditorActionListener((v, actionId, event) -> {
            String input = binding.actvTagInput.getText() != null ? binding.actvTagInput.getText().toString().trim() : "";
            if (!input.isEmpty()) {
                if (addTag(input)) {
                    binding.actvTagInput.setText("");
                }
                return true;
            }
            return false;
        });

        // Listen to Enter key natively if IME action is not triggered (e.g. physical keyboard)
        binding.actvTagInput.setOnKeyListener((v, keyCode, event) -> {
            if (event.getAction() == android.view.KeyEvent.ACTION_DOWN &&
                (keyCode == android.view.KeyEvent.KEYCODE_ENTER || keyCode == android.view.KeyEvent.KEYCODE_NUMPAD_ENTER)) {
                String input = binding.actvTagInput.getText() != null ? binding.actvTagInput.getText().toString().trim() : "";
                if (!input.isEmpty()) {
                    if (addTag(input)) {
                        binding.actvTagInput.setText("");
                    }
                    return true; // consume the event
                }
            }
            return false;
        });

        binding.btnSubmit.setOnClickListener(v -> handleSubmit());
    }

    private boolean addTag(String rawTag) {
        if (rawTag == null || rawTag.trim().isEmpty()) return false;

        String cleanTag = rawTag.trim().toLowerCase()
                .replaceAll("^#", "")
                .replaceAll("\\s+", "-");

        if (cleanTag.length() < 3) {
            Toast.makeText(requireContext(), R.string.msg_tag_too_short, Toast.LENGTH_SHORT).show();
            return false;
        }

        if (selectedTags.size() >= 5) {
            Toast.makeText(requireContext(), R.string.msg_max_tags_reached, Toast.LENGTH_SHORT).show();
            return false;
        }

        if (!selectedTags.contains(cleanTag)) {
            selectedTags.add(cleanTag);
            renderSelectedTagChips();
        }
        return true;
    }

    private void renderSelectedTagChips() {
        binding.chipGroupSelectedTags.removeAllViews();
        for (String tag : selectedTags) {
            Chip chip = new Chip(requireContext());
            chip.setText("# " + tag);
            chip.setCloseIconVisible(true);
            chip.setOnCloseIconClickListener(v -> {
                selectedTags.remove(tag);
                renderSelectedTagChips();
            });
            binding.chipGroupSelectedTags.addView(chip);
        }
    }

    private void handleSubmit() {
        String title = binding.etPostTitle.getText() != null ? binding.etPostTitle.getText().toString().trim() : "";
        String content = binding.etPostContent.getText() != null ? binding.etPostContent.getText().toString().trim() : "";

        if (title.isEmpty()) {
            Toast.makeText(requireContext(), R.string.msg_validation_title_empty, Toast.LENGTH_SHORT).show();
            return;
        }
        if (content.isEmpty()) {
            Toast.makeText(requireContext(), R.string.msg_validation_content_empty, Toast.LENGTH_SHORT).show();
            return;
        }
        if (selectedCommunitySlug.isEmpty() || selectedCommunityName.isEmpty()) {
            Toast.makeText(requireContext(), R.string.msg_validation_community_empty, Toast.LENGTH_SHORT).show();
            return;
        }

        String postType = binding.toggleGroupPostType.getCheckedButtonId() == R.id.btnQA
                ? Constants.POST_TYPE_QA : Constants.POST_TYPE_DISCUSSION;

        viewModel.submitPost(
                requireContext(),
                editPostId,
                selectedCommunitySlug,
                selectedCommunityName,
                postType,
                title,
                content,
                selectedTags,
                selectedImageUri,
                existingImageUrl
        );
    }

    private void observeViewModel() {
        viewModel.getEditingPost().observe(getViewLifecycleOwner(), this::populateEditForm);

        viewModel.getCommunities().observe(getViewLifecycleOwner(), communities -> {
            loadedCommunities.clear();
            if (communities != null) {
                loadedCommunities.addAll(communities);
            }
            if ((editPostId == null || editPostId.trim().isEmpty()) && !loadedCommunities.isEmpty()) {
                Community matched = null;
                if (!communitySlugArg.isEmpty()) {
                    for (Community c : loadedCommunities) {
                        if (communitySlugArg.equals(c.getSlug())) {
                            matched = c;
                            break;
                        }
                    }
                }
                if (matched == null && selectedCommunitySlug.isEmpty()) {
                    matched = loadedCommunities.get(0);
                }
                if (matched != null) {
                    selectedCommunitySlug = matched.getSlug() != null ? matched.getSlug() : "";
                    selectedCommunityName = matched.getName() != null ? matched.getName() : selectedCommunitySlug;
                    binding.tvSelectedCommunity.setText(selectedCommunityName);
                }
            }
        });

        viewModel.getSuggestedTags().observe(getViewLifecycleOwner(), tags -> {
            if (tags != null && !tags.isEmpty()) {
                suggestedTags.clear();
                suggestedTags.addAll(tags);
                setupSuggestedTagChips();
            }
        });

        viewModel.getIsLoading().observe(getViewLifecycleOwner(), isLoading -> {
            binding.btnSubmit.setEnabled(!isLoading);
        });

        viewModel.getStatusMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.getError().observe(getViewLifecycleOwner(), errorMsg -> {
            if (errorMsg != null && !errorMsg.isEmpty()) {
                Toast.makeText(requireContext(), errorMsg, Toast.LENGTH_LONG).show();
            }
        });

        viewModel.getIsSuccess().observe(getViewLifecycleOwner(), isSuccess -> {
            if (Boolean.TRUE.equals(isSuccess)) {
                int successMsg = editPostId != null ? R.string.msg_post_updated_success : R.string.msg_post_created_success;
                Toast.makeText(requireContext(), successMsg, Toast.LENGTH_SHORT).show();
                Navigation.findNavController(requireView()).navigateUp();
            }
        });
    }

    private void populateEditForm(Post post) {
        if (post == null) return;

        binding.etPostTitle.setText(post.getTitle() != null ? post.getTitle() : "");
        binding.etPostContent.setText(post.getContent() != null ? post.getContent() : "");

        if (Constants.POST_TYPE_QA.equalsIgnoreCase(post.getPostType())) {
            binding.toggleGroupPostType.check(R.id.btnQA);
        } else {
            binding.toggleGroupPostType.check(R.id.btnDiscussion);
        }

        if (post.getCommunitySlug() != null) {
            selectedCommunitySlug = post.getCommunitySlug();
        }
        if (post.getCommunityName() != null) {
            selectedCommunityName = post.getCommunityName();
            binding.tvSelectedCommunity.setText(selectedCommunityName);
        }
        binding.tvSelectedCommunity.setEnabled(false);
        binding.tvSelectedCommunity.setAlpha(0.6f);

        if (post.getTags() != null) {
            selectedTags.clear();
            selectedTags.addAll(post.getTags());
            renderSelectedTagChips();
        }

        if (post.getImageUrl() != null && !post.getImageUrl().trim().isEmpty()) {
            existingImageUrl = post.getImageUrl();
            binding.layoutImagePreview.setVisibility(View.VISIBLE);
            Glide.with(this).load(existingImageUrl).centerCrop().into(binding.ivPostImage);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
