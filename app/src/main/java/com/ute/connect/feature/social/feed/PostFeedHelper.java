package com.ute.connect.feature.social.feed;

import com.ute.connect.core.model.Post;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Pure ranking helper for the "Dành cho bạn" feed tab.
 */
public final class PostFeedHelper {
    private PostFeedHelper() {}

    private static long score(Post post) {
        // upvoteCount already includes downvotes as negative votes.
        return (long) post.getUpvoteCount() + 2L * post.getCommentCount();
    }

    public static List<Post> rankForYouPosts(List<Post> candidates, Set<String> joinedCommunitySlugs, int limit) {
        List<Post> result = new ArrayList<>();
        if (candidates == null || candidates.isEmpty() || limit <= 0) {
            return result;
        }

        List<Post> joinedPosts = new ArrayList<>();
        List<Post> otherPosts = new ArrayList<>();
        boolean hasJoined = joinedCommunitySlugs != null && !joinedCommunitySlugs.isEmpty();

        for (Post post : candidates) {
            if (post == null) continue;
            if (hasJoined && post.getCommunitySlug() != null && joinedCommunitySlugs.contains(post.getCommunitySlug())) {
                joinedPosts.add(post);
            } else {
                otherPosts.add(post);
            }
        }

        Comparator<Post> popularityOrder = (a, b) -> {
            int scoreCmp = Long.compare(score(b), score(a));
            if (scoreCmp != 0) return scoreCmp;
            long ta = a.getCreatedAt() != null ? a.getCreatedAt().toDate().getTime() : 0L;
            long tb = b.getCreatedAt() != null ? b.getCreatedAt().toDate().getTime() : 0L;
            return Long.compare(tb, ta);
        };

        joinedPosts.sort(popularityOrder);
        otherPosts.sort(popularityOrder);

        result.addAll(joinedPosts);
        result.addAll(otherPosts);
        if (result.size() > limit) {
            return new ArrayList<>(result.subList(0, limit));
        }
        return result;
    }
}
