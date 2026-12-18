package com.ute.connect.feature.social.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.firestore.FirebaseFirestore;
import com.ute.connect.core.firebase.FirebaseService;
import com.ute.connect.core.model.Community;
import com.ute.connect.core.model.User;
import com.ute.connect.core.session.SessionManager;
import com.ute.connect.core.utils.Constants;
import com.ute.connect.feature.social.community.CommunityMember;
import com.ute.connect.feature.social.data.CommunityRepository;

import java.util.ArrayList;
import java.util.List;

public class CommunityViewModel extends ViewModel {
    private final CommunityRepository repository;

    private final MutableLiveData<List<Community>> communitiesLiveData = new MutableLiveData<>();
    private final MutableLiveData<Community> currentCommunityLiveData = new MutableLiveData<>();
    private final MutableLiveData<List<CommunityMember>> membersLiveData = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Boolean> isLoadingLiveData = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorLiveData = new MutableLiveData<>();

    private final MutableLiveData<List<String>> joinedSlugsLiveData = new MutableLiveData<>(new ArrayList<>());
    private String cachedUserFaculty = "";

    public CommunityViewModel() {
        repository = new CommunityRepository();
    }

    public LiveData<List<Community>> getCommunities() {
        return communitiesLiveData;
    }

    public LiveData<Community> getCurrentCommunity() {
        return currentCommunityLiveData;
    }

    public LiveData<List<CommunityMember>> getMembers() {
        return membersLiveData;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoadingLiveData;
    }

    public LiveData<String> getError() {
        return errorLiveData;
    }

    public void clearError() {
        errorLiveData.setValue(null);
    }

    public LiveData<List<String>> getJoinedSlugs() {
        return joinedSlugsLiveData;
    }

    public void loadAllCommunities() {
        isLoadingLiveData.setValue(true);
        repository.getAllCommunities(new CommunityRepository.OnCommunitiesLoadedListener() {
            @Override
            public void onSuccess(List<Community> communities) {
                communitiesLiveData.setValue(communities);
                isLoadingLiveData.setValue(false);
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Lỗi tải danh sách cộng đồng: " + e.getMessage());
                isLoadingLiveData.setValue(false);
            }
        });
    }

    public void loadCommunityBySlug(String slug) {
        if (slug == null || slug.isEmpty()) return;
        isLoadingLiveData.setValue(true);
        repository.getCommunityBySlug(slug, new CommunityRepository.OnSingleCommunityLoadedListener() {
            @Override
            public void onSuccess(Community community) {
                currentCommunityLiveData.setValue(community);
                isLoadingLiveData.setValue(false);
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Lỗi tải cộng đồng: " + e.getMessage());
                isLoadingLiveData.setValue(false);
            }
        });
    }

    public void loadCommunityMembers(String slug) {
        if (slug == null || slug.isEmpty()) return;
        repository.getCommunityMembers(slug, new CommunityRepository.OnMembersLoadedListener() {
            @Override
            public void onSuccess(List<CommunityMember> members) {
                membersLiveData.setValue(members);
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Lỗi tải danh sách thành viên: " + e.getMessage());
            }
        });
    }

    public void loadUserJoinedCommunities() {
        String uid = SessionManager.getCurrentUid();
        if (uid == null || uid.trim().isEmpty()) {
            cachedUserFaculty = "";
            joinedSlugsLiveData.setValue(new ArrayList<>());
            return;
        }
        cachedUserFaculty = "";
        FirebaseFirestore db = FirebaseService.getInstance().getFirestore();
        if (db == null) {
            joinedSlugsLiveData.setValue(new ArrayList<>());
            return;
        }
        db.collection(Constants.COL_USERS).document(uid)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        User user = documentSnapshot.toObject(User.class);
                        if (user != null) {
                            if (user.getFaculty() != null) {
                                cachedUserFaculty = user.getFaculty();
                            }
                            if (user.getJoinedCommunities() != null) {
                                joinedSlugsLiveData.setValue(new ArrayList<>(user.getJoinedCommunities()));
                                return;
                            }
                        }
                    }
                    joinedSlugsLiveData.setValue(new ArrayList<>());
                })
                .addOnFailureListener(e -> {
                    // Fallback an toàn cho cộng đồng hiện tại theo đúng Firestore rules (không dùng collectionGroup)
                    Community current = currentCommunityLiveData.getValue();
                    if (current != null && current.getSlug() != null) {
                        repository.checkJoinStatus(current.getSlug(), uid, new CommunityRepository.OnJoinStatusLoadedListener() {
                            @Override
                            public void onSuccess(boolean isJoined) {
                                List<String> slugs = new ArrayList<>();
                                if (isJoined) slugs.add(current.getSlug());
                                joinedSlugsLiveData.setValue(slugs);
                            }

                            @Override
                            public void onError(Exception err) {
                                joinedSlugsLiveData.setValue(new ArrayList<>());
                            }
                        });
                    }
                });
    }

    public void toggleJoinCommunity(Community community) {
        if (community == null) return;

        String uid = SessionManager.getCurrentUid();
        String displayName = SessionManager.getCurrentDisplayName();
        String faculty = (cachedUserFaculty != null && !cachedUserFaculty.isEmpty())
                ? cachedUserFaculty : "";

        // Optimistically update local joined slugs
        List<String> currentSlugs = new ArrayList<>(joinedSlugsLiveData.getValue() != null ? joinedSlugsLiveData.getValue() : new ArrayList<>());
        if (currentSlugs.contains(community.getSlug())) {
            currentSlugs.remove(community.getSlug());
        } else {
            currentSlugs.add(community.getSlug());
        }
        joinedSlugsLiveData.setValue(currentSlugs);

        repository.toggleJoinCommunity(community.getSlug(), uid, displayName, faculty, new CommunityRepository.OnActionResultListener() {
            @Override
            public void onSuccess() {
                loadUserJoinedCommunities();
                if (currentCommunityLiveData.getValue() != null &&
                    currentCommunityLiveData.getValue().getSlug().equals(community.getSlug())) {
                    loadCommunityBySlug(community.getSlug());
                    loadCommunityMembers(community.getSlug());
                }
                loadAllCommunities(); // update counts in list
            }

            @Override
            public void onError(Exception e) {
                errorLiveData.setValue("Lỗi cập nhật tham gia cộng đồng: " + e.getMessage());
                loadUserJoinedCommunities(); // revert optimistic update
            }
        });
    }
}
