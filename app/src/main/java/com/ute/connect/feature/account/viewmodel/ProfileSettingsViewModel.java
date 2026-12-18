package com.ute.connect.feature.account.viewmodel;

import android.content.Context;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.ute.connect.core.model.User;
import com.ute.connect.core.model.UserSession;
import com.ute.connect.core.session.SessionManager;
import com.ute.connect.core.storage.MediaStorageService;
import com.ute.connect.feature.account.data.ProfileSettingsRepository;
import com.ute.connect.feature.account.data.ProfileSettingsRepository.NotificationPrefs;

import java.util.List;

/**
 * [TV1] ViewModel for Task T03 (Screen 16 Edit Profile & Screen 18 Settings).
 */
public class ProfileSettingsViewModel extends ViewModel {
    private final ProfileSettingsRepository repository = new ProfileSettingsRepository();

    private final MutableLiveData<User> user = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> isUploadingAvatar = new MutableLiveData<>(false);
    private final MutableLiveData<String> uploadedAvatarUrl = new MutableLiveData<>();
    private final MutableLiveData<Boolean> profileSaved = new MutableLiveData<>(false);
    private final MutableLiveData<NotificationPrefs> notificationPrefs = new MutableLiveData<>();
    private final MutableLiveData<Boolean> prefsSaved = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<List<UserSession>> sessions = new MutableLiveData<>();
    private final MutableLiveData<Boolean> sessionsFromFirestore = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> passwordChanged = new MutableLiveData<>(false);
    private final MutableLiveData<String> revokedSessionId = new MutableLiveData<>();

    public LiveData<User> getUser() {
        return user;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }

    public LiveData<Boolean> getIsUploadingAvatar() {
        return isUploadingAvatar;
    }

    public LiveData<String> getUploadedAvatarUrl() {
        return uploadedAvatarUrl;
    }

    public LiveData<Boolean> getProfileSaved() {
        return profileSaved;
    }

    public LiveData<NotificationPrefs> getNotificationPrefs() {
        return notificationPrefs;
    }

    public LiveData<Boolean> getPrefsSaved() {
        return prefsSaved;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<List<UserSession>> getSessions() {
        return sessions;
    }

    public LiveData<Boolean> getSessionsFromFirestore() {
        return sessionsFromFirestore;
    }

    public LiveData<Boolean> getPasswordChanged() {
        return passwordChanged;
    }

    public LiveData<String> getRevokedSessionId() {
        return revokedSessionId;
    }

    public void clearError() {
        errorMessage.setValue(null);
    }

    public void consumeProfileSaved() {
        profileSaved.setValue(false);
    }

    public void consumePrefsSaved() {
        prefsSaved.setValue(false);
    }

    public void consumePasswordChanged() {
        passwordChanged.setValue(false);
    }

    public void consumeRevokedSessionId() {
        revokedSessionId.setValue(null);
    }

    public void loadCurrentUser() {
        isLoading.setValue(true);
        repository.loadCurrentUser(new ProfileSettingsRepository.OnUserLoadedListener() {
            @Override
            public void onSuccess(@NonNull User loaded) {
                isLoading.setValue(false);
                user.setValue(loaded);
            }

            @Override
            public void onError(@NonNull String message) {
                isLoading.setValue(false);
                errorMessage.setValue(message);
            }
        });
    }

    public void uploadAvatar(@NonNull Context context, @NonNull Uri imageUri) {
        errorMessage.setValue(null);
        isUploadingAvatar.setValue(true);
        MediaStorageService.getInstance().uploadAvatar(
                context,
                imageUri,
                SessionManager.getCurrentUid(),
                new MediaStorageService.UploadCallback() {
                    @Override
                    public void onSuccess(@NonNull String publicUrl) {
                        isUploadingAvatar.setValue(false);
                        uploadedAvatarUrl.setValue(publicUrl);
                    }

                    @Override
                    public void onError(@NonNull String message) {
                        isUploadingAvatar.setValue(false);
                        errorMessage.setValue(message);
                    }
                }
        );
    }

    public void saveProfile(@NonNull String displayName,
                            @NonNull String bio,
                            @NonNull String faculty,
                            @NonNull String avatarUrl) {
        errorMessage.setValue(null);
        isLoading.setValue(true);
        repository.updateProfile(displayName, bio, faculty, avatarUrl,
                new ProfileSettingsRepository.OnActionListener() {
                    @Override
                    public void onSuccess() {
                        isLoading.setValue(false);
                        profileSaved.setValue(true);
                    }

                    @Override
                    public void onError(@NonNull String message) {
                        isLoading.setValue(false);
                        errorMessage.setValue(message);
                    }
                });
    }

    public void loadNotificationPrefs(@NonNull Context context) {
        repository.loadNotificationPrefs(context, notificationPrefs::setValue);
    }

    public void saveNotificationPrefs(@NonNull Context context,
                                      boolean notifyComments,
                                      boolean notifyUpvotes,
                                      boolean notifyCommunities) {
        NotificationPrefs prefs = new NotificationPrefs(notifyComments, notifyUpvotes, notifyCommunities);
        notificationPrefs.setValue(prefs);
        repository.saveNotificationPrefs(context, prefs,
                new ProfileSettingsRepository.OnActionListener() {
                    @Override
                    public void onSuccess() {
                        prefsSaved.setValue(true);
                    }

                    @Override
                    public void onError(@NonNull String message) {
                        errorMessage.setValue(message);
                    }
                });
    }

    public void signOut() {
        repository.signOut();
    }

    public void changePassword(@NonNull String currentPassword, @NonNull String newPassword) {
        errorMessage.setValue(null);
        isLoading.setValue(true);
        repository.changePassword(currentPassword, newPassword,
                new ProfileSettingsRepository.OnActionListener() {
                    @Override
                    public void onSuccess() {
                        isLoading.setValue(false);
                        passwordChanged.setValue(true);
                    }

                    @Override
                    public void onError(@NonNull String message) {
                        isLoading.setValue(false);
                        errorMessage.setValue(message);
                    }
                });
    }

    public void loadSessions() {
        repository.loadSessions(new ProfileSettingsRepository.OnSessionsLoadedListener() {
            @Override
            public void onSuccess(@NonNull ProfileSettingsRepository.SessionsPayload payload) {
                sessionsFromFirestore.setValue(payload.fromFirestore);
                sessions.setValue(payload.sessions);
            }

            @Override
            public void onError(@NonNull String message) {
                errorMessage.setValue(message);
            }
        });
    }

    public void revokeSession(@NonNull String sessionId) {
        errorMessage.setValue(null);
        repository.revokeSession(sessionId, new ProfileSettingsRepository.OnActionListener() {
            @Override
            public void onSuccess() {
                revokedSessionId.setValue(sessionId);
                loadSessions();
            }

            @Override
            public void onError(@NonNull String message) {
                errorMessage.setValue(message);
            }
        });
    }
}
