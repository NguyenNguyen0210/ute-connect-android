package com.ute.connect.core.utils;

public final class Constants {
    private Constants() {}

    // Firestore Root Collections
    public static final String COL_USERS = "users";
    public static final String COL_POSTS = "posts";
    public static final String COL_COMMUNITIES = "communities";
    public static final String COL_TAGS = "tags";
    public static final String COL_REPORTS = "reports";

    // Firestore Subcollections
    public static final String SUB_COMMENTS = "comments";
    public static final String SUB_VOTES = "votes";
    public static final String SUB_MEMBERS = "members";
    public static final String SUB_SAVED_POSTS = "savedPosts";
    public static final String SUB_NOTIFICATIONS = "notifications";
    public static final String SUB_SESSIONS = "sessions";

    // Firebase Storage Folders
    public static final String STORAGE_AVATARS = "avatars";
    public static final String STORAGE_POSTS = "posts";

    // Post Types
    public static final String POST_TYPE_DISCUSSION = "DISCUSSION";
    public static final String POST_TYPE_QA = "QA";

    // Navigation Argument Keys (matching nav_graph.xml)
    public static final String ARG_POST_ID = "postId";
    public static final String ARG_COMMUNITY_SLUG = "communitySlug";
    public static final String ARG_TAG_SLUG = "tagSlug";
    public static final String ARG_EDIT_POST_ID = "editPostId";
    public static final String ARG_EMAIL = "email";
    public static final String ARG_OOB_CODE = "oobCode";

    // Demo / Dev Fallback User (for TV2 independent testing before Auth merge)
    public static final String DEMO_UID = "demo_ute_student_01";
    public static final String DEMO_DISPLAY_NAME = "Nguyễn Nguyên";
    public static final String DEMO_EMAIL = "22110001@student.hcmute.edu.vn";
    public static final String DEMO_FACULTY = "Công nghệ thông tin";
    public static final String DEMO_BIO = "Sinh viên CNTT · HCMUTE";

    // HCMUTE Faculties (used in Onboarding & Edit Profile)
    public static final String[] FACULTIES = new String[] {
            "Công nghệ thông tin",
            "Điện - Điện tử",
            "Cơ khí Chế tạo máy",
            "Cơ khí Động lực",
            "Kinh tế",
            "Xây dựng",
            "Công nghệ Hóa học & Thực phẩm",
            "Ngoại ngữ",
            "In và Truyền thông"
    };
}
