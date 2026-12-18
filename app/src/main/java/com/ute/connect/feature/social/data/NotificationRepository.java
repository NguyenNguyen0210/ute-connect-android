package com.ute.connect.feature.social.data;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.WriteBatch;
import com.ute.connect.core.firebase.FirebaseService;
import com.ute.connect.core.model.NotificationItem;
import com.ute.connect.core.utils.Constants;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class NotificationRepository {
    private final FirebaseFirestore db;

    public NotificationRepository() {
        db = FirebaseService.getInstance().getFirestore();
    }

    public interface OnNotificationsLoadedListener {
        void onSuccess(List<NotificationItem> notifications);
        void onError(Exception e);
    }

    public interface OnActionResultListener {
        void onSuccess();
        void onError(Exception e);
    }

    // Lấy danh sách thông báo của user hiện tại (users/{uid}/notifications)
    public void getNotifications(String uid, OnNotificationsLoadedListener listener) {
        if (uid == null || uid.trim().isEmpty()) {
            if (listener != null) listener.onSuccess(new ArrayList<>());
            return;
        }
        db.collection(Constants.COL_USERS).document(uid)
                .collection(Constants.SUB_NOTIFICATIONS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .get()
                .addOnSuccessListener(snaps -> {
                    List<NotificationItem> list = parseNotifications(snaps != null ? snaps.getDocuments() : null);
                    if (listener != null) listener.onSuccess(list);
                })
                .addOnFailureListener(e -> {
                    // Fallback nếu document cũ thiếu trường createdAt
                    db.collection(Constants.COL_USERS).document(uid)
                            .collection(Constants.SUB_NOTIFICATIONS)
                            .limit(50)
                            .get()
                            .addOnSuccessListener(snaps -> {
                                List<NotificationItem> list = parseNotifications(snaps != null ? snaps.getDocuments() : null);
                                Collections.sort(list, newestFirst());
                                if (listener != null) listener.onSuccess(list);
                            })
                            .addOnFailureListener(err -> {
                                if (listener != null) listener.onError(err);
                            });
                });
    }

    // Đánh dấu 1 thông báo là đã đọc (read = true)
    public void markAsRead(String uid, String notificationId, OnActionResultListener listener) {
        if (uid == null || uid.trim().isEmpty() || notificationId == null || notificationId.trim().isEmpty()) {
            if (listener != null) listener.onSuccess();
            return;
        }
        db.collection(Constants.COL_USERS).document(uid)
                .collection(Constants.SUB_NOTIFICATIONS)
                .document(notificationId)
                .update("read", true)
                .addOnSuccessListener(unused -> {
                    if (listener != null) listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    if (listener != null) listener.onError(e);
                });
    }

    // Đánh dấu hàng loạt tất cả thông báo chưa đọc thành read = true bằng WriteBatch
    public void markAllAsRead(String uid, List<String> unreadNotificationIds, OnActionResultListener listener) {
        if (uid == null || uid.trim().isEmpty() || unreadNotificationIds == null || unreadNotificationIds.isEmpty()) {
            if (listener != null) listener.onSuccess();
            return;
        }

        WriteBatch batch = db.batch();
        for (String notifId : unreadNotificationIds) {
            if (notifId != null && !notifId.trim().isEmpty()) {
                DocumentReference ref = db.collection(Constants.COL_USERS).document(uid)
                        .collection(Constants.SUB_NOTIFICATIONS).document(notifId);
                batch.update(ref, "read", true);
            }
        }

        batch.commit()
                .addOnSuccessListener(unused -> {
                    if (listener != null) listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    if (listener != null) listener.onError(e);
                });
    }

    // Tạo thông báo mới cho người nhận (users/{targetUid}/notifications/{autoId})
    public void createNotification(String targetUid, String type, String message, String targetPostId) {
        if (targetUid == null || targetUid.trim().isEmpty()
                || message == null || message.trim().isEmpty()) {
            return;
        }
        DocumentReference notifRef = db.collection(Constants.COL_USERS)
                .document(targetUid.trim())
                .collection(Constants.SUB_NOTIFICATIONS)
                .document();

        NotificationItem item = new NotificationItem(
                notifRef.getId(),
                type != null ? type : "COMMUNITY",
                message.trim(),
                targetPostId != null ? targetPostId : "",
                false,
                Timestamp.now()
        );
        notifRef.set(item);
    }

    private List<NotificationItem> parseNotifications(List<DocumentSnapshot> docs) {
        List<NotificationItem> result = new ArrayList<>();
        if (docs == null) return result;
        for (DocumentSnapshot doc : docs) {
            NotificationItem item = doc.toObject(NotificationItem.class);
            if (item != null) {
                if (item.getId() == null || item.getId().isEmpty()) {
                    item.setId(doc.getId());
                }
                result.add(item);
            }
        }
        return result;
    }

    private Comparator<NotificationItem> newestFirst() {
        return (a, b) -> {
            long ta = a.getCreatedAt() != null ? a.getCreatedAt().toDate().getTime() : 0L;
            long tb = b.getCreatedAt() != null ? b.getCreatedAt().toDate().getTime() : 0L;
            return Long.compare(tb, ta);
        };
    }
}
