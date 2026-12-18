package com.ute.connect.core.firebase;

import android.os.Build;
import android.util.Log;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;
import com.ute.connect.core.model.Comment;
import com.ute.connect.core.model.Community;
import com.ute.connect.core.model.NotificationItem;
import com.ute.connect.core.model.Post;
import com.ute.connect.core.model.Tag;
import com.ute.connect.core.model.User;
import com.ute.connect.core.model.UserSession;
import com.ute.connect.core.session.SessionManager;
import com.ute.connect.core.utils.Constants;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * [BASE] Comprehensive seed data for all 20 screens of UTE Connect.
 * Automatically runs once on app startup when Cloud Firestore has no communities yet.
 * Seeds: communities, community members, verified course tags, sample users,
 * 6 posts, nested comments, saved posts, notifications, and active device sessions.
 */
public final class DemoDataSeeder {
    private static final String TAG = "DemoDataSeeder";

    private DemoDataSeeder() {}

    public static void seedIfEmpty() {
        if (!SessionManager.isLoggedIn()) {
            Log.i(TAG, "Skipping DemoDataSeeder because no valid session is active.");
            return;
        }
        FirebaseService service = FirebaseService.getInstance();
        if (!service.isConfigured() || service.getFirestore() == null) {
            Log.i(TAG, "Skipping DemoDataSeeder because Firebase is not configured yet.");
            return;
        }

        FirebaseFirestore db = service.getFirestore();
        db.collection(Constants.COL_COMMUNITIES)
                .limit(1)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot != null && snapshot.isEmpty()) {
                        runSeedBatch(db, SessionManager.getCurrentUid());
                    }
                })
                .addOnFailureListener(e -> Log.w(TAG, "Could not check seed state: " + e.getMessage()));
    }

    /**
     * Seeds initial personal subcollections (welcome notification + active device session)
     * for a newly registered user in Task T01.
     */
    public static void seedForNewUser(String uid) {
        FirebaseService service = FirebaseService.getInstance();
        if (!service.isConfigured() || service.getFirestore() == null || uid == null || uid.isEmpty()) {
            return;
        }
        FirebaseFirestore db = service.getFirestore();
        WriteBatch batch = db.batch();

        NotificationItem welcome = new NotificationItem(
                "notif_welcome",
                "COMMUNITY",
                "Chào mừng bạn gia nhập cộng đồng sinh viên UTE Connect!",
                "post_seed_01",
                false,
                Timestamp.now()
        );
        batch.set(db.collection(Constants.COL_USERS).document(uid)
                .collection(Constants.SUB_NOTIFICATIONS).document(welcome.getId()), welcome);

        String deviceName = Build.MANUFACTURER + " " + Build.MODEL;
        String sessionId = SessionManager.getDeviceSessionId();
        UserSession session = new UserSession(
                sessionId,
                deviceName,
                "Android " + Build.VERSION.RELEASE,
                Timestamp.now(),
                true
        );
        batch.set(db.collection(Constants.COL_USERS).document(uid)
                .collection(Constants.SUB_SESSIONS).document(sessionId), session);

        batch.commit()
                .addOnSuccessListener(unused -> Log.i(TAG, "Seeded welcome data for user " + uid))
                .addOnFailureListener(e -> Log.w(TAG, "Failed to seed new user data", e));
    }

    private static Timestamp minutesAgo(long minutes) {
        return new Timestamp(new Date(System.currentTimeMillis() - minutes * 60_000L));
    }

    private static void runSeedBatch(FirebaseFirestore db, String activeUid) {
        WriteBatch batch = db.batch();

        // 1. Seed 6 Communities (Figma Screen 09 & 10)
        List<Community> communities = Arrays.asList(
                new Community("ute-cntt", "UTE CNTT", "\uD83D\uDCBB", "Nơi chia sẻ kiến thức và kết nối sinh viên CNTT.", 2400, 128, true),
                new Community("goc-hoc-tap", "Góc học tập", "\uD83D\uDCDA", "Tài liệu môn học, đề ôn cuối kỳ và kinh nghiệm học tập.", 2400, 96, true),
                new Community("tan-sinh-vien", "Tân sinh viên", "\uD83C\uDF93", "Hỏi đáp nhập học, đăng ký tín chỉ và đời sống năm nhất.", 1520, 64, true),
                new Community("doi-song-ute", "Đời sống UTE", "\u2615", "Ký túc xá, quán ăn quanh trường và chuyện sinh viên.", 1890, 82, true),
                new Community("ky-thuat", "Kỹ thuật", "\u2699\uFE0F", "Cộng đồng sinh viên khối ngành kỹ thuật HCMUTE.", 1120, 45, true),
                new Community("cau-lac-bo", "Câu lạc bộ", "\uD83C\uDFC6", "Thông tin hoạt động câu lạc bộ, đội, nhóm tại UTE.", 980, 39, true)
        );
        for (Community c : communities) {
            batch.set(db.collection(Constants.COL_COMMUNITIES).document(c.getSlug()), c);
        }

        // 2. Seed Verified Course & Topic Tags (Figma Screen 07, 11, 12)
        List<Tag> tags = Arrays.asList(
                new Tag("it002", "IT002", "Cấu trúc dữ liệu và giải thuật", true, true, 128),
                new Tag("co-so-du-lieu", "CSDL", "Cơ sở dữ liệu", true, true, 74),
                new Tag("mobile", "LTDD", "Lập trình di động", true, true, 63),
                new Tag("android-java", "ANDROID", "Android Java", false, false, 41),
                new Tag("asp-net-core", "DOTNET", "ASP.NET Core", false, false, 38),
                new Tag("on-tap", "ONTAP", "Ôn tập cuối kỳ", false, false, 52)
        );
        for (Tag t : tags) {
            batch.set(db.collection(Constants.COL_TAGS).document(t.getSlug()), t);
        }

        // 3. Seed Current Active User Profile (strictly respects isOwner(uid) rule)
        String demoUid = (activeUid != null && !activeUid.isEmpty()) ? activeUid : Constants.DEMO_UID;
        User demoUser = new User(demoUid, Constants.DEMO_DISPLAY_NAME, Constants.DEMO_EMAIL);
        demoUser.setFaculty(Constants.DEMO_FACULTY);
        demoUser.setBio(Constants.DEMO_BIO);
        demoUser.setOnboardingCompleted(true);
        demoUser.setEmailVerified(true);
        demoUser.setJoinedCommunities(Arrays.asList("ute-cntt", "goc-hoc-tap"));
        demoUser.setPostCount(4);
        demoUser.setCommentCount(3);
        batch.set(db.collection(Constants.COL_USERS).document(demoUser.getUid()), demoUser);

        String minhAnhUid = "demo_ute_student_02";
        String minhAnhName = "Minh Anh";
        String huuPhucUid = "demo_ute_student_03";
        String huuPhucName = "Hữu Phúc";

        // 4. Seed Current User Membership in 2 Communities (Figma Screen 10 -> Tab Thành viên)
        for (String joinedSlug : Arrays.asList("ute-cntt", "goc-hoc-tap")) {
            Map<String, Object> memberDoc = new HashMap<>();
            memberDoc.put("uid", demoUser.getUid());
            memberDoc.put("displayName", demoUser.getDisplayName());
            memberDoc.put("faculty", demoUser.getFaculty());
            memberDoc.put("joinedAt", minutesAgo(120));
            batch.set(db.collection(Constants.COL_COMMUNITIES).document(joinedSlug)
                    .collection(Constants.SUB_MEMBERS).document(demoUser.getUid()), memberDoc);
        }

        // 5. Seed 6 Realistic Posts (covering all filters, communities, and tags)
        List<Post> posts = Arrays.asList(
                new Post("post_seed_01", demoUid, Constants.DEMO_DISPLAY_NAME,
                        "ute-cntt", "UTE CNTT", Constants.POST_TYPE_QA,
                        "Xin kinh nghiệm học CTDL",
                        "Mình đang chuẩn bị thi cuối kỳ môn Cấu trúc dữ liệu và giải thuật, anh chị có tài liệu ôn tập không ạ?",
                        Arrays.asList("it002", "on-tap"), "", 24, 3, minutesAgo(25)),
                new Post("post_seed_02", minhAnhUid, minhAnhName,
                        "ute-cntt", "UTE CNTT", Constants.POST_TYPE_DISCUSSION,
                        "Tìm nhóm học Mobile Android Java",
                        "Nhóm mình đang làm đồ án cuối kỳ Lập trình di động bằng Java + Firebase, cần thêm bạn cùng review UI và test Firestore.",
                        Arrays.asList("mobile", "android-java"), "", 19, 1, minutesAgo(45)),
                new Post("post_seed_03", demoUid, Constants.DEMO_DISPLAY_NAME,
                        "goc-hoc-tap", "Góc học tập", Constants.POST_TYPE_QA,
                        "Review môn học kỳ tới",
                        "Mọi người cho mình xin review môn Cơ sở dữ liệu và cách ôn phần chuẩn hóa BCNF nhé!",
                        Collections.singletonList("co-so-du-lieu"), "", 31, 0, minutesAgo(90)),
                new Post("post_seed_04", huuPhucUid, huuPhucName,
                        "ute-cntt", "UTE CNTT", Constants.POST_TYPE_QA,
                        "Độ phức tạp thuật toán O(n log n)",
                        "Mình chưa hiểu rõ vì sao Merge Sort luôn là O(n log n) còn Quick Sort trường hợp xấu nhất lại là O(n^2), ai giải thích giúp với?",
                        Collections.singletonList("it002"), "", 42, 0, minutesAgo(180)),
                new Post("post_seed_05", demoUid, Constants.DEMO_DISPLAY_NAME,
                        "goc-hoc-tap", "Góc học tập", Constants.POST_TYPE_DISCUSSION,
                        "Tổng hợp đề ôn cuối kỳ IT002",
                        "Cùng chia sẻ các dạng bài tập cây nhị phân tìm kiếm, đồ thị BFS/DFS và bảng băm hay ra thi cuối kỳ.",
                        Arrays.asList("it002", "on-tap"), "", 57, 0, minutesAgo(360)),
                new Post("post_seed_06", demoUid, Constants.DEMO_DISPLAY_NAME,
                        "doi-song-ute", "Đời sống UTE", Constants.POST_TYPE_DISCUSSION,
                        "Góc học nhóm yên tĩnh quanh HCMUTE",
                        "Chia sẻ danh sách các quán cà phê học bài có ổ cắm mạnh và thư viện trung tâm mở cửa cuối tuần.",
                        Collections.singletonList("on-tap"), "", 15, 0, minutesAgo(720))
        );
        for (Post p : posts) {
            batch.set(db.collection(Constants.COL_POSTS).document(p.getId()), p);
        }

        // 6. Seed Comments & Nested Reply (Figma Screen 08)
        List<Comment> post01Comments = Arrays.asList(
                new Comment("cmt_01", "post_seed_01", minhAnhUid, minhAnhName,
                        "Bạn có thể xem các bài cùng thẻ #it002 nhé, có bộ đề tổng hợp rất sát.",
                        null, 8, minutesAgo(8)),
                new Comment("cmt_02", "post_seed_01", demoUid, Constants.DEMO_DISPLAY_NAME,
                        "Cảm ơn Minh Anh nhiều nhé, mình vừa lưu lại để tối nay ôn!",
                        "cmt_01", 2, minutesAgo(5)),
                new Comment("cmt_03", "post_seed_01", huuPhucUid, huuPhucName,
                        "Mình có bộ flashcard ôn tập độ phức tạp thuật toán khá hữu ích.",
                        null, 5, minutesAgo(15))
        );
        for (Comment c : post01Comments) {
            batch.set(db.collection(Constants.COL_POSTS).document("post_seed_01")
                    .collection(Constants.SUB_COMMENTS).document(c.getId()), c);
        }

        Comment post02Comment = new Comment("cmt_04", "post_seed_02", demoUid, Constants.DEMO_DISPLAY_NAME,
                "Cho mình tham gia cùng với, mình phụ trách phần Firebase Authentication và Firestore!",
                null, 3, minutesAgo(20));
        batch.set(db.collection(Constants.COL_POSTS).document("post_seed_02")
                .collection(Constants.SUB_COMMENTS).document(post02Comment.getId()), post02Comment);

        // 7. Seed Saved Posts for Demo User (Figma Screen 17)
        for (String savedId : Arrays.asList("post_seed_01", "post_seed_05")) {
            Map<String, Object> savedDoc = new HashMap<>();
            savedDoc.put("postId", savedId);
            savedDoc.put("savedAt", minutesAgo(30));
            batch.set(db.collection(Constants.COL_USERS).document(demoUid)
                    .collection(Constants.SUB_SAVED_POSTS).document(savedId), savedDoc);
        }

        // 8. Seed 4 Notifications for Demo User (Figma Screen 14: 2 unread + 2 read)
        List<NotificationItem> notifications = Arrays.asList(
                new NotificationItem("notif_01", "COMMENT",
                        "Minh Anh đã bình luận về bài viết của bạn", "post_seed_01", false, minutesAgo(5)),
                new NotificationItem("notif_02", "UPVOTE",
                        "Bài viết của bạn nhận 10 lượt upvote", "post_seed_01", false, minutesAgo(10)),
                new NotificationItem("notif_03", "REPLY",
                        "Có câu trả lời mới trong chủ đề IT002", "post_seed_04", true, minutesAgo(15)),
                new NotificationItem("notif_04", "COMMUNITY",
                        "Cộng đồng UTE CNTT có bài viết mới", "post_seed_02", true, minutesAgo(20))
        );
        for (NotificationItem n : notifications) {
            batch.set(db.collection(Constants.COL_USERS).document(demoUid)
                    .collection(Constants.SUB_NOTIFICATIONS).document(n.getId()), n);
        }

        // 9. Seed Active Device Session (Figma Screen 19)
        String deviceName = Build.MANUFACTURER + " " + Build.MODEL;
        UserSession currentSession = new UserSession(
                "session_current",
                deviceName,
                "Android " + Build.VERSION.RELEASE,
                Timestamp.now(),
                true
        );
        batch.set(db.collection(Constants.COL_USERS).document(demoUid)
                .collection(Constants.SUB_SESSIONS).document(currentSession.getSessionId()), currentSession);

        batch.commit()
                .addOnSuccessListener(unused -> Log.i(TAG, "Seeded full UTE Connect demo dataset successfully."))
                .addOnFailureListener(e -> Log.w(TAG, "Failed to seed demo dataset: " + e.getMessage()));
    }
}
