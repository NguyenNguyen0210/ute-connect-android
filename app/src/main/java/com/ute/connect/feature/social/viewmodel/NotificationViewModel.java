package com.ute.connect.feature.social.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.ute.connect.core.model.NotificationItem;
import com.ute.connect.core.session.SessionManager;
import com.ute.connect.feature.social.data.NotificationRepository;

import java.util.ArrayList;
import java.util.List;

public class NotificationViewModel extends ViewModel {

    public enum FilterTab {
        ALL,
        UNREAD
    }

    private final NotificationRepository repository;

    private final List<NotificationItem> allNotificationsCache = new ArrayList<>();
    private final MutableLiveData<List<NotificationItem>> displayedNotificationsLiveData = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Integer> unreadCountLiveData = new MutableLiveData<>(0);
    private final MutableLiveData<Boolean> isLoadingLiveData = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorLiveData = new MutableLiveData<>();
    private final MutableLiveData<String> statusMessageLiveData = new MutableLiveData<>();

    private FilterTab currentFilter = FilterTab.ALL;
    private boolean isMarkingAllRead = false;

    public NotificationViewModel() {
        repository = new NotificationRepository();
    }

    public LiveData<List<NotificationItem>> getDisplayedNotifications() {
        return displayedNotificationsLiveData;
    }

    public LiveData<Integer> getUnreadCount() {
        return unreadCountLiveData;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoadingLiveData;
    }

    public LiveData<String> getError() {
        return errorLiveData;
    }

    public LiveData<String> getStatusMessage() {
        return statusMessageLiveData;
    }

    public FilterTab getCurrentFilter() {
        return currentFilter;
    }

    public void clearError() {
        errorLiveData.setValue(null);
    }

    public void clearStatusMessage() {
        statusMessageLiveData.setValue(null);
    }

    public void setFilter(FilterTab filter) {
        this.currentFilter = filter != null ? filter : FilterTab.ALL;
        applyFilter();
    }

    public void loadNotifications() {
        String uid = SessionManager.getCurrentUid();
        isLoadingLiveData.setValue(true);

        repository.getNotifications(uid, new NotificationRepository.OnNotificationsLoadedListener() {
            @Override
            public void onSuccess(List<NotificationItem> notifications) {
                allNotificationsCache.clear();
                if (notifications != null) {
                    allNotificationsCache.addAll(notifications);
                }
                isLoadingLiveData.setValue(false);
                applyFilter();
            }

            @Override
            public void onError(Exception e) {
                isLoadingLiveData.setValue(false);
                errorLiveData.setValue("Lỗi tải thông báo: " + e.getMessage());
            }
        });
    }

    public void markAsRead(NotificationItem item) {
        if (item == null || item.isRead() || item.getId() == null || item.getId().isEmpty()) {
            return;
        }
        String uid = SessionManager.getCurrentUid();

        // Optimistic update để chấm xanh biến mất ngay lập tức
        for (NotificationItem n : allNotificationsCache) {
            if (item.getId().equals(n.getId())) {
                n.setRead(true);
                break;
            }
        }
        applyFilter();

        repository.markAsRead(uid, item.getId(), new NotificationRepository.OnActionResultListener() {
            @Override
            public void onSuccess() {
                // Đã đồng bộ lên Firestore
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Lỗi đánh dấu đã đọc: " + e.getMessage());
                loadNotifications();
            }
        });
    }

    public void markAllAsRead() {
        if (isMarkingAllRead) return;

        List<String> unreadIds = new ArrayList<>();
        for (NotificationItem n : allNotificationsCache) {
            if (!n.isRead() && n.getId() != null && !n.getId().isEmpty()) {
                unreadIds.add(n.getId());
            }
        }

        if (unreadIds.isEmpty()) {
            statusMessageLiveData.setValue("Tất cả thông báo đã được đọc");
            return;
        }

        isMarkingAllRead = true;
        String uid = SessionManager.getCurrentUid();

        // Optimistic update toàn bộ danh sách
        for (NotificationItem n : allNotificationsCache) {
            n.setRead(true);
        }
        applyFilter();

        repository.markAllAsRead(uid, unreadIds, new NotificationRepository.OnActionResultListener() {
            @Override
            public void onSuccess() {
                isMarkingAllRead = false;
                statusMessageLiveData.setValue("Đã đánh dấu đọc tất cả thông báo");
            }

            @Override
            public void onError(Exception e) {
                isMarkingAllRead = false;
                errorLiveData.setValue("Lỗi đánh dấu đọc tất cả: " + e.getMessage());
                loadNotifications();
            }
        });
    }

    private void applyFilter() {
        int unread = 0;
        List<NotificationItem> filtered = new ArrayList<>();
        for (NotificationItem n : allNotificationsCache) {
            if (!n.isRead()) {
                unread++;
            }
            if (currentFilter == FilterTab.ALL || !n.isRead()) {
                filtered.add(n);
            }
        }
        unreadCountLiveData.setValue(unread);
        displayedNotificationsLiveData.setValue(filtered);
    }
}
