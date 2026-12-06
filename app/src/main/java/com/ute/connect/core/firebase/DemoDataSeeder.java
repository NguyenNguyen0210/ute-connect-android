package com.ute.connect.core.firebase;

import android.util.Log;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;
import com.ute.connect.core.model.Community;
import com.ute.connect.core.model.Post;
import com.ute.connect.core.model.Tag;
import com.ute.connect.core.model.User;
import com.ute.connect.core.utils.Constants;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * [BASE] Seeds initial HCMUTE communities, verified course tags, demo user, and sample posts
 * into Cloud Firestore if the database is empty.
 */
public final class DemoDataSeeder {
    private static final String TAG = "DemoDataSeeder";

    private DemoDataSeeder() {}

    public static void seedIfEmpty() {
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
                        runSeedBatch(db);
                    }
                })
                .addOnFailureListener(e -> Log.w(TAG, "Could not check seed state", e));
    }

    private static void runSeedBatch(FirebaseFirestore db) {
        WriteBatch batch = db.batch();

        // 1. Seed 6 Communities (matching Figma Screen 09)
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

        // 2. Seed Verified Course & Topic Tags (matching Figma Screens 07 & 11)
        List<Tag> tags = Arrays.asList(
                new Tag("it002", "IT002", "Cấu trúc dữ liệu và giải thuật", true, true, 128),
                new Tag("co-so-du-lieu", "CSDL", "Cơ sở dữ liệu", true, true, 74),
                new Tag("mobile", "LTDD", "Lập trình di động", true, true, 63),
                new Tag("android-java", "ANDROID", "Android Java", false, false, 41),
                new Tag("on-tap", "ONTAP", "Ôn tập cuối kỳ", false, false, 52)
        );
        for (Tag t : tags) {
            batch.set(db.collection(Constants.COL_TAGS).document(t.getSlug()), t);
        }

        // 3. Seed Demo User (for DEV_BYPASS_AUTH mode)
        User demoUser = new User(Constants.DEMO_UID, Constants.DEMO_DISPLAY_NAME, Constants.DEMO_EMAIL);
        demoUser.setFaculty(Constants.DEMO_FACULTY);
        demoUser.setBio(Constants.DEMO_BIO);
        demoUser.setOnboardingCompleted(true);
        demoUser.setEmailVerified(true);
        demoUser.setJoinedCommunities(Arrays.asList("ute-cntt", "goc-hoc-tap"));
        demoUser.setPostCount(3);
        demoUser.setCommentCount(12);
        batch.set(db.collection(Constants.COL_USERS).document(demoUser.getUid()), demoUser);

        // 4. Seed Sample Posts (matching Figma Screens 07 & 11)
        Timestamp now = Timestamp.now();
        List<Post> posts = Arrays.asList(
                new Post("post_seed_01", Constants.DEMO_UID, Constants.DEMO_DISPLAY_NAME,
                        "ute-cntt", "UTE CNTT", Constants.POST_TYPE_QA,
                        "Xin kinh nghiệm học CTDL",
                        "Mình đang chuẩn bị thi cuối kỳ môn Cấu trúc dữ liệu và giải thuật, anh chị có tài liệu ôn tập không ạ?",
                        Arrays.asList("it002", "on-tap"), "", 24, 12, now),
                new Post("post_seed_02", Constants.DEMO_UID, Constants.DEMO_DISPLAY_NAME,
                        "ute-cntt", "UTE CNTT", Constants.POST_TYPE_DISCUSSION,
                        "Tìm nhóm học Lập trình di động",
                        "Nhóm mình làm đồ án cuối kỳ Android Java + Firebase, cần thêm bạn cùng ôn tập và review UI.",
                        Arrays.asList("mobile", "android-java"), "", 18, 6, now),
                new Post("post_seed_03", Constants.DEMO_UID, Constants.DEMO_DISPLAY_NAME,
                        "goc-hoc-tap", "Góc học tập", Constants.POST_TYPE_QA,
                        "Review môn học kỳ tới",
                        "Mọi người cho mình xin review môn Cơ sở dữ liệu và cách ôn phần chuẩn hóa nhé!",
                        Collections.singletonList("co-so-du-lieu"), "", 31, 9, now)
        );
        for (Post p : posts) {
            batch.set(db.collection(Constants.COL_POSTS).document(p.getId()), p);
        }

        batch.commit()
                .addOnSuccessListener(unused -> Log.i(TAG, "Seeded UTE Connect demo data successfully."))
                .addOnFailureListener(e -> Log.w(TAG, "Failed to seed demo data", e));
    }
}
