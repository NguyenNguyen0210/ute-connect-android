package com.ute.connect.feature.social.notification;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.ute.connect.R;
import com.ute.connect.core.model.NotificationItem;
import com.ute.connect.core.utils.Constants;
import com.ute.connect.databinding.FragmentNotificationsBinding;
import com.ute.connect.feature.social.viewmodel.NotificationViewModel;

public class NotificationsFragment extends Fragment implements NotificationAdapter.OnNotificationClickListener {

    private FragmentNotificationsBinding binding;
    private NotificationViewModel viewModel;
    private NotificationAdapter adapter;
    private boolean hasItems = false;
    private boolean isLoading = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentNotificationsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(NotificationViewModel.class);
        adapter = new NotificationAdapter(this);

        binding.recyclerViewNotifications.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerViewNotifications.setAdapter(adapter);

        // Hiển thị nút Back khi đi từ Cài đặt sang Thông báo
        NavController navController = Navigation.findNavController(view);
        boolean openedFromSettings = navController.getPreviousBackStackEntry() != null
                && navController.getPreviousBackStackEntry().getDestination().getId() == R.id.settingsFragment;
        binding.btnBack.setVisibility(openedFromSettings ? View.VISIBLE : View.GONE);

        syncFilterChip();
        setupListeners();
        observeViewModel();

        viewModel.loadNotifications();
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        if (binding != null) {
            int checkedId = binding.chipGroupNotifFilter.getCheckedChipId();
            viewModel.setFilter(checkedId == R.id.chipFilterUnread
                    ? NotificationViewModel.FilterTab.UNREAD
                    : NotificationViewModel.FilterTab.ALL);
        }
    }

    private void syncFilterChip() {
        if (viewModel.getCurrentFilter() == NotificationViewModel.FilterTab.UNREAD) {
            binding.chipGroupNotifFilter.check(R.id.chipFilterUnread);
        } else {
            binding.chipGroupNotifFilter.check(R.id.chipFilterAll);
        }
    }

    private void setupListeners() {
        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        binding.btnMarkAllRead.setOnClickListener(v -> viewModel.markAllAsRead());

        binding.chipGroupNotifFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(R.id.chipFilterUnread)) {
                viewModel.setFilter(NotificationViewModel.FilterTab.UNREAD);
            } else if (checkedIds.contains(R.id.chipFilterAll)) {
                viewModel.setFilter(NotificationViewModel.FilterTab.ALL);
            }
        });

        binding.swipeRefreshLayout.setOnRefreshListener(() -> viewModel.loadNotifications());
    }

    private void observeViewModel() {
        viewModel.getDisplayedNotifications().observe(getViewLifecycleOwner(), notifications -> {
            hasItems = notifications != null && !notifications.isEmpty();
            adapter.submitList(notifications);
            updateEmptyState();
        });

        viewModel.getUnreadCount().observe(getViewLifecycleOwner(), unreadCount -> {
            boolean hasUnread = unreadCount != null && unreadCount > 0;
            binding.btnMarkAllRead.setAlpha(hasUnread ? 1.0f : 0.5f);
        });

        viewModel.getIsLoading().observe(getViewLifecycleOwner(), loading -> {
            isLoading = Boolean.TRUE.equals(loading);
            binding.swipeRefreshLayout.setRefreshing(isLoading);
            updateEmptyState();
        });

        viewModel.getStatusMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
                viewModel.clearStatusMessage();
            }
        });

        viewModel.getError().observe(getViewLifecycleOwner(), errorMsg -> {
            if (errorMsg != null && !errorMsg.isEmpty()) {
                Toast.makeText(requireContext(), errorMsg, Toast.LENGTH_SHORT).show();
                viewModel.clearError();
            }
        });
    }

    private void updateEmptyState() {
        if (binding == null) return;
        boolean showEmpty = !hasItems && !isLoading;
        binding.layoutEmptyNotifications.setVisibility(showEmpty ? View.VISIBLE : View.GONE);
        if (showEmpty) {
            binding.tvEmptyNotifications.setText(
                    viewModel.getCurrentFilter() == NotificationViewModel.FilterTab.UNREAD
                            ? R.string.empty_unread_notifications
                            : R.string.empty_notifications
            );
        }
    }

    @Override
    public void onNotificationClick(@NonNull NotificationItem item) {
        viewModel.markAsRead(item);

        if (getView() != null && item.getTargetPostId() != null && !item.getTargetPostId().trim().isEmpty()) {
            Bundle args = new Bundle();
            args.putString(Constants.ARG_POST_ID, item.getTargetPostId().trim());
            Navigation.findNavController(getView()).navigate(R.id.action_notifications_to_postDetail, args);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
