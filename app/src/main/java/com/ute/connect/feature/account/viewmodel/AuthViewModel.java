package com.ute.connect.feature.account.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.ute.connect.core.model.Community;
import com.ute.connect.core.model.User;
import com.ute.connect.feature.account.data.AccountRepository;

import java.util.List;

/**
 * [TV1] Shared ViewModel for T01 Auth & Onboarding screens (01, 02, 06).
 */
public class AuthViewModel extends ViewModel {
    private final AccountRepository repository = new AccountRepository();

    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<User> loggedInUser = new MutableLiveData<>();
    private final MutableLiveData<User> registeredUser = new MutableLiveData<>();
    private final MutableLiveData<List<Community>> suggestedCommunities = new MutableLiveData<>();
    private final MutableLiveData<Boolean> onboardingCompleted = new MutableLiveData<>(false);

    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<User> getLoggedInUser() {
        return loggedInUser;
    }

    public LiveData<User> getRegisteredUser() {
        return registeredUser;
    }

    public LiveData<List<Community>> getSuggestedCommunities() {
        return suggestedCommunities;
    }

    public LiveData<Boolean> getOnboardingCompleted() {
        return onboardingCompleted;
    }

    public void clearError() {
        errorMessage.setValue(null);
    }

    public void consumeLoggedInUser() {
        loggedInUser.setValue(null);
    }

    public void consumeRegisteredUser() {
        registeredUser.setValue(null);
    }

    public void consumeOnboardingCompleted() {
        onboardingCompleted.setValue(false);
    }

    public void login(@NonNull String email, @NonNull String password) {
        errorMessage.setValue(null);
        isLoading.setValue(true);
        repository.login(email, password, new AccountRepository.OnAuthSuccessListener() {
            @Override
            public void onSuccess(@NonNull User user) {
                isLoading.setValue(false);
                loggedInUser.setValue(user);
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
        repository.register(displayName, email, password, new AccountRepository.OnAuthSuccessListener() {
            @Override
            public void onSuccess(@NonNull User user) {
                isLoading.setValue(false);
                registeredUser.setValue(user);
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
}
