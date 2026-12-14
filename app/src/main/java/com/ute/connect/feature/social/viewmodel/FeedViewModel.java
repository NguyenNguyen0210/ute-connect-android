package com.ute.connect.feature.social.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.ute.connect.core.model.Post;
import com.ute.connect.feature.social.data.PostRepository;

import java.util.List;

public class FeedViewModel extends ViewModel {
    private final PostRepository repository;

    private final MutableLiveData<List<Post>> postsLiveData =  new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoadingLiveData = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorLiveData = new MutableLiveData<>();

    public enum FilterType {
        FOR_YOU,
        FOLLOWING,
        LATEST
    }

    private FilterType currentFilter = FilterType.FOR_YOU;

    public FeedViewModel() {
        repository = new PostRepository();
    }

    public LiveData<List<Post>> getPosts() {
        return postsLiveData;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoadingLiveData;
    }

    public LiveData<String> getError() {
        return errorLiveData;
    }

    public void loadPosts(FilterType filterType) {
        this.currentFilter = filterType;
        switch (filterType) {
            case FOLLOWING:
                loadFollowingPosts();
                break;
            case LATEST:
                loadLatestPosts();
                break;
            case FOR_YOU:
            default:
                loadForYouPosts();
                break;
        }
    }

    public void refreshCurrentFeed() {
        loadPosts(currentFilter);
    }

    public void loadForYouPosts() {
        currentFilter = FilterType.FOR_YOU;
        isLoadingLiveData.setValue(true);
        repository.getForYouPosts(new PostRepository.OnPostLoadedListener() {
            @Override
            public void onSuccess(List<Post> posts) {
                postsLiveData.setValue(posts);
                isLoadingLiveData.setValue(false);
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Lỗi tải bài viết: " + e.getMessage());
                isLoadingLiveData.setValue(false);
            }
        });
    }

    public void loadFollowingPosts() {
        currentFilter = FilterType.FOLLOWING;
        isLoadingLiveData.setValue(true);
        repository.getFollowingPosts(new PostRepository.OnPostLoadedListener() {
            @Override
            public void onSuccess(List<Post> posts) {
                postsLiveData.setValue(posts);
                isLoadingLiveData.setValue(false);
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Lỗi tải bài viết: " + e.getMessage());
                isLoadingLiveData.setValue(false);
            }
        });
    }

    public void loadLatestPosts() {
        currentFilter = FilterType.LATEST;
        isLoadingLiveData.setValue(true);
        repository.getLatestPosts(new PostRepository.OnPostLoadedListener() {
            @Override
            public void onSuccess(List<Post> posts) {
                postsLiveData.setValue(posts);
                isLoadingLiveData.setValue(false);
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Lỗi tải bài viết: " + e.getMessage());
                isLoadingLiveData.setValue(false);
            }
        });
    }

}
