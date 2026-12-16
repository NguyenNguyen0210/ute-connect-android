package com.ute.connect.feature.social.data;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.ute.connect.core.firebase.FirebaseService;
import com.ute.connect.core.model.Community;
import com.ute.connect.core.utils.Constants;
import com.ute.connect.feature.social.community.CommunityMember;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CommunityRepository {
    private final FirebaseFirestore db;

    public CommunityRepository() {
        db = FirebaseService.getInstance().getFirestore();
    }

    public interface OnCommunitiesLoadedListener {
        void onSuccess(List<Community> communities);
        void onError(Exception e);
    }

    public interface OnSingleCommunityLoadedListener {
        void onSuccess(Community community);
        void onError(Exception e);
    }

    public interface OnJoinStatusLoadedListener {
        void onSuccess(boolean isJoined);
        void onError(Exception e);
    }

    public interface OnActionResultListener {
        void onSuccess();
        void onError(Exception e);
    }

    public interface OnMembersLoadedListener {
        void onSuccess(List<CommunityMember> members);
        void onError(Exception e);
    }

    // Get all active communities, ordered by member count
    public void getAllCommunities(OnCommunitiesLoadedListener listener) {
        db.collection(Constants.COL_COMMUNITIES)
                .orderBy("memberCount", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<Community> list = new ArrayList<>();
                    if (!queryDocumentSnapshots.isEmpty()) {
                        for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                            Community c = doc.toObject(Community.class);
                            if (c != null && c.isActive()) {
                                list.add(c);
                            }
                        }
                    }
                    listener.onSuccess(list);
                })
                .addOnFailureListener(listener::onError);
    }

    // Get single community by slug
    public void getCommunityBySlug(String slug, OnSingleCommunityLoadedListener listener) {
        db.collection(Constants.COL_COMMUNITIES).document(slug)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Community c = documentSnapshot.toObject(Community.class);
                        listener.onSuccess(c);
                    } else {
                        listener.onError(new Exception("Không tìm thấy cộng đồng"));
                    }
                })
                .addOnFailureListener(listener::onError);
    }

    // Get members list for a community
    public void getCommunityMembers(String slug, OnMembersLoadedListener listener) {
        if (slug == null || slug.isEmpty()) {
            if (listener != null) listener.onSuccess(new ArrayList<>());
            return;
        }
        db.collection(Constants.COL_COMMUNITIES).document(slug)
                .collection(Constants.SUB_MEMBERS)
                .orderBy("joinedAt", Query.Direction.DESCENDING)
                .limit(50)
                .get()
                .addOnSuccessListener(querySnaps -> {
                    List<CommunityMember> members = new ArrayList<>();
                    if (querySnaps != null) {
                        for (DocumentSnapshot doc : querySnaps.getDocuments()) {
                            CommunityMember m = doc.toObject(CommunityMember.class);
                            if (m != null) {
                                if (m.getUid() == null || m.getUid().isEmpty()) {
                                    m.setUid(doc.getId());
                                }
                                members.add(m);
                            }
                        }
                    }
                    if (listener != null) listener.onSuccess(members);
                })
                .addOnFailureListener(e -> {
                    db.collection(Constants.COL_COMMUNITIES).document(slug)
                            .collection(Constants.SUB_MEMBERS)
                            .limit(50)
                            .get()
                            .addOnSuccessListener(querySnaps -> {
                                List<CommunityMember> members = new ArrayList<>();
                                if (querySnaps != null) {
                                    for (DocumentSnapshot doc : querySnaps.getDocuments()) {
                                        CommunityMember m = doc.toObject(CommunityMember.class);
                                        if (m != null) {
                                            if (m.getUid() == null || m.getUid().isEmpty()) {
                                                m.setUid(doc.getId());
                                            }
                                            members.add(m);
                                        }
                                    }
                                }
                                if (listener != null) listener.onSuccess(members);
                            })
                            .addOnFailureListener(err -> {
                                if (listener != null) listener.onError(err);
                            });
                });
    }

    // Check if current user joined a community
    public void checkJoinStatus(String slug, String uid, OnJoinStatusLoadedListener listener) {
        if (uid == null || slug == null) {
            listener.onSuccess(false);
            return;
        }
        db.collection(Constants.COL_COMMUNITIES).document(slug)
                .collection(Constants.SUB_MEMBERS).document(uid)
                .get()
                .addOnSuccessListener(doc -> listener.onSuccess(doc.exists()))
                .addOnFailureListener(listener::onError);
    }

    // Toggle Join/Leave community using transaction
    public void toggleJoinCommunity(String slug, String uid, String displayName, String faculty, OnActionResultListener listener) {
        if (slug == null || uid == null) return;

        db.runTransaction(transaction -> {
            var communityRef = db.collection(Constants.COL_COMMUNITIES).document(slug);
            var memberRef = communityRef.collection(Constants.SUB_MEMBERS).document(uid);
            var userRef = db.collection(Constants.COL_USERS).document(uid);

            var memberSnap = transaction.get(memberRef);
            var communitySnap = transaction.get(communityRef);
            var userSnap = transaction.get(userRef);

            long currentMembers = communitySnap.exists() && communitySnap.contains("memberCount")
                    ? communitySnap.getLong("memberCount") : 0;

            if (memberSnap.exists()) {
                // Leave
                transaction.delete(memberRef);
                transaction.update(communityRef, "memberCount", Math.max(0, currentMembers - 1));
                if (userSnap.exists()) {
                    transaction.update(userRef, "joinedCommunities", FieldValue.arrayRemove(slug));
                }
            } else {
                // Join
                Map<String, Object> memberData = new HashMap<>();
                memberData.put("uid", uid);
                memberData.put("displayName", displayName != null ? displayName : "User");
                memberData.put("faculty", faculty != null ? faculty : "");
                memberData.put("joinedAt", Timestamp.now());

                transaction.set(memberRef, memberData);
                transaction.update(communityRef, "memberCount", currentMembers + 1);
                if (userSnap.exists()) {
                    transaction.update(userRef, "joinedCommunities", FieldValue.arrayUnion(slug));
                } else {
                    Map<String, Object> userData = new HashMap<>();
                    userData.put("uid", uid);
                    userData.put("displayName", displayName != null ? displayName : "User");
                    userData.put("joinedCommunities", java.util.Arrays.asList(slug));
                    transaction.set(userRef, userData, com.google.firebase.firestore.SetOptions.merge());
                }
            }
            return null;
        }).addOnSuccessListener(unused -> {
            if (listener != null) listener.onSuccess();
        }).addOnFailureListener(e -> {
            if (listener != null) listener.onError(e);
        });
    }
}
