package com.ute.connect.feature.account.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.ute.connect.core.model.Community;
import com.ute.connect.core.session.SessionManager;
import com.ute.connect.feature.account.data.AccountRepository;

import java.util.List;

/**
 * [TV1] Shared ViewModel for T01/T02 Auth & Onboarding screens (01 - 06).
 */
public class AuthViewModel extends ViewModel {
    private static final long RESEND_COOLDOWN_MS = 60_000L;

    private final AccountRepository repository = new AccountRepository();

    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> isSendingEmail = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<AccountRepository.LoginResult> loginResult = new MutableLiveData<>();
    private final MutableLiveData<AccountRepository.RegisterResult> registerResult = new MutableLiveData<>();
    private final MutableLiveData<List<Community>> suggestedCommunities = new MutableLiveData<>();
    private final MutableLiveData<Boolean> onboardingCompleted = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> verificationEmailSentEvent = new MutableLiveData<>(false);
    private final MutableLiveData<SessionManager.StartDestination> verifiedNextDestination = new MutableLiveData<>();
    private final MutableLiveData<Boolean> resetEmailSent = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> passwordResetDone = new MutableLiveData<>(false);

    private boolean initialVerifyBannerConsumed = false;
    private long resendAvailableAtMs = 0L;

    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }

    public LiveData<Boolean> getIsSendingEmail() {
        return isSendingEmail;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<AccountRepository.LoginResult> getLoginResult() {
        return loginResult;
    }

    public LiveData<AccountRepository.RegisterResult> getRegisterResult() {
        return registerResult;
    }

    public LiveData<List<Community>> getSuggestedCommunities() {
        return suggestedCommunities;
    }

    public LiveData<Boolean> getOnboardingCompleted() {
        return onboardingCompleted;
    }

    public LiveData<Boolean> getVerificationEmailSentEvent() {
        return verificationEmailSentEvent;
    }

    public LiveData<SessionManager.StartDestination> getVerifiedNextDestination() {
        return verifiedNextDestination;
    }

    public LiveData<Boolean> getResetEmailSent() {
        return resetEmailSent;
    }

    public LiveData<Boolean> getPasswordResetDone() {
        return passwordResetDone;
    }

    public boolean consumeInitialVerifyBanner() {
        if (initialVerifyBannerConsumed) {
            return false;
        }
        initialVerifyBannerConsumed = true;
        return true;
    }

    public void startResendCooldownIfNeeded() {
        if (getResendRemainingMs() <= 0L) {
            resendAvailableAtMs = System.currentTimeMillis() + RESEND_COOLDOWN_MS;
        }
    }

    public long getResendRemainingMs() {
        return Math.max(0L, resendAvailableAtMs - System.currentTimeMillis());
    }

    public void clearError() {
        errorMessage.setValue(null);
    }

    public void consumeLoginResult() {
        loginResult.setValue(null);
    }

    public void consumeRegisterResult() {
        registerResult.setValue(null);
    }

    public void consumeOnboardingCompleted() {
        onboardingCompleted.setValue(false);
    }

    public void consumeVerificationEmailSentEvent() {
        verificationEmailSentEvent.setValue(false);
    }

    public void consumeVerifiedNextDestination() {
        verifiedNextDestination.setValue(null);
    }

    public void consumeResetEmailSent() {
        resetEmailSent.setValue(false);
    }

    public void consumePasswordResetDone() {
        passwordResetDone.setValue(false);
    }

    public void login(@NonNull String email, @NonNull String password) {
        errorMessage.setValue(null);
        isLoading.setValue(true);
        repository.login(email, password, new AccountRepository.OnLoginSuccessListener() {
            @Override
            public void onSuccess(@NonNull AccountRepository.LoginResult result) {
                isLoading.setValue(false);
                loginResult.setValue(result);
            }

            @Override
            public void onError(@NonNull String message) {
                isLoading.setValue(false);
                errorMessage.setValue(message);
            }
        });
    }

    public void register(@NonNull String displayName, @NonNull String email, @NonNull String password) {
        errorMessage.setValue(null);
        isLoading.setValue(true);
        repository.register(displayName, email, password, new AccountRepository.OnRegisterSuccessListener() {
            @Override
            public void onSuccess(@NonNull AccountRepository.RegisterResult result) {
                isLoading.setValue(false);
                registerResult.setValue(result);
            }

            @Override
            public void onError(@NonNull String message) {
                isLoading.setValue(false);
                errorMessage.setValue(message);
            }
        });
    }

    public void loadSuggestedCommunities() {
        repository.loadSuggestedCommunities(new AccountRepository.OnCommunitiesLoadedListener() {
            @Override
            public void onSuccess(@NonNull List<Community> communities) {
                suggestedCommunities.setValue(communities);
            }

            @Override
            public void onError(@NonNull String message) {
                errorMessage.setValue(message);
            }
        });
    }

    public void completeOnboarding(@NonNull String faculty, @NonNull List<String> communitySlugs) {
        errorMessage.setValue(null);
        isLoading.setValue(true);
        repository.completeOnboarding(faculty, communitySlugs, new AccountRepository.OnActionListener() {
            @Override
            public void onSuccess() {
                isLoading.setValue(false);
                onboardingCompleted.setValue(true);
            }

            @Override
            public void onError(@NonNull String message) {
                isLoading.setValue(false);
                errorMessage.setValue(message);
            }
        });
    }

    public void skipOnboarding() {
        errorMessage.setValue(null);
        isLoading.setValue(true);
        repository.skipOnboarding(new AccountRepository.OnActionListener() {
            @Override
            public void onSuccess() {
                isLoading.setValue(false);
                onboardingCompleted.setValue(true);
            }

            @Override
            public void onError(@NonNull String message) {
                isLoading.setValue(false);
                errorMessage.setValue(message);
            }
        });
    }

    public void sendVerificationEmail() {
        if (Boolean.TRUE.equals(isSendingEmail.getValue())) {
            return;
        }
        errorMessage.setValue(null);
        isSendingEmail.setValue(true);
        repository.sendVerificationEmail(new AccountRepository.OnActionListener() {
            @Override
            public void onSuccess() {
                isSendingEmail.setValue(false);
                resendAvailableAtMs = System.currentTimeMillis() + RESEND_COOLDOWN_MS;
                verificationEmailSentEvent.setValue(true);
            }

            @Override
            public void onError(@NonNull String message) {
                isSendingEmail.setValue(false);
                errorMessage.setValue(message);
            }
        });
    }

    public void checkEmailVerified(boolean silent) {
        if (Boolean.TRUE.equals(isLoading.getValue())) {
            return;
        }
        if (!silent) {
            errorMessage.setValue(null);
            isLoading.setValue(true);
        }
        repository.checkEmailVerified(new AccountRepository.OnVerificationCheckListener() {
            @Override
            public void onVerified(boolean isOnboardingCompleted) {
                if (!silent) {
                    isLoading.setValue(false);
                }
                verifiedNextDestination.setValue(isOnboardingCompleted
                        ? SessionManager.StartDestination.HOME
                        : SessionManager.StartDestination.ONBOARDING);
            }

            @Override
            public void onNotVerified(@NonNull String message) {
                if (!silent) {
                    isLoading.setValue(false);
                    errorMessage.setValue(message);
                }
            }

            @Override
            public void onError(@NonNull String message) {
                if (!silent) {
                    isLoading.setValue(false);
                    errorMessage.setValue(message);
                }
            }
        });
    }

    public void sendPasswordResetEmail(@NonNull String email) {
        errorMessage.setValue(null);
        isLoading.setValue(true);
        repository.sendPasswordResetEmail(email, new AccountRepository.OnActionListener() {
            @Override
            public void onSuccess() {
                isLoading.setValue(false);
                resetEmailSent.setValue(true);
            }

            @Override
            public void onError(@NonNull String message) {
                isLoading.setValue(false);
                errorMessage.setValue(message);
            }
        });
    }

    public void confirmPasswordReset(@Nullable String oobCode, @NonNull String newPassword) {
        errorMessage.setValue(null);
        isLoading.setValue(true);
        repository.confirmPasswordReset(oobCode, newPassword, new AccountRepository.OnActionListener() {
            @Override
            public void onSuccess() {
                isLoading.setValue(false);
                passwordResetDone.setValue(true);
            }

            @Override
            public void onError(@NonNull String message) {
                isLoading.setValue(false);
                errorMessage.setValue(message);
            }
        });
    }
}
