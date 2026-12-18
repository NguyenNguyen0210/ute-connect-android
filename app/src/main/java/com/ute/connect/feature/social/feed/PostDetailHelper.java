package com.ute.connect.feature.social.feed;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.ute.connect.core.model.Post;

/**
 * Pure helper for Post Detail (Screen 08) permission checks and share text formatting.
 */
public final class PostDetailHelper {
    private static final int MAX_SHARE_SNIPPET_LENGTH = 240;

    private PostDetailHelper() {}

    public static boolean canEditOrDelete(@Nullable String currentUid, @Nullable String authorId) {
        return currentUid != null && !currentUid.trim().isEmpty()
                && authorId != null && currentUid.equals(authorId);
    }

    public static boolean canReport(@Nullable String currentUid, @Nullable String authorId) {
        if (currentUid == null || currentUid.trim().isEmpty()) {
            return false;
        }
        return authorId == null || !currentUid.equals(authorId);
    }

    @NonNull
    public static String buildShareText(@NonNull Post post) {
        String title = post.getTitle() != null ? post.getTitle().trim() : "";
        String slug = post.getCommunitySlug() != null ? post.getCommunitySlug().trim() : "";
        String content = post.getContent() != null ? post.getContent().trim() : "";

        StringBuilder sb = new StringBuilder();
        if (!title.isEmpty()) {
            sb.append(title);
        }
        if (!slug.isEmpty()) {
            if (sb.length() > 0) sb.append("\n");
            sb.append("Cộng đồng: c/").append(slug);
        }
        if (!content.isEmpty()) {
            if (sb.length() > 0) sb.append("\n\n");
            if (content.length() > MAX_SHARE_SNIPPET_LENGTH) {
                sb.append(content.substring(0, MAX_SHARE_SNIPPET_LENGTH).trim()).append("…");
            } else {
                sb.append(content);
            }
        }
        if (sb.length() == 0) {
            sb.append("Bài viết trên UTE Connect");
        }
        return sb.toString();
    }
}
