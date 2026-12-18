package com.ute.connect.feature.social;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.ute.connect.core.model.Post;
import com.ute.connect.feature.social.feed.PostDetailHelper;

import org.junit.Test;

public class PostDetailLogicTest {

    @Test
    public void permissions_allowOwnerEditDeleteAndBlockSelfReport() {
        assertTrue(PostDetailHelper.canEditOrDelete("uid_owner", "uid_owner"));
        assertFalse(PostDetailHelper.canEditOrDelete("uid_other", "uid_owner"));
        assertFalse(PostDetailHelper.canEditOrDelete("", "uid_owner"));

        assertFalse(PostDetailHelper.canReport("uid_owner", "uid_owner"));
        assertTrue(PostDetailHelper.canReport("uid_other", "uid_owner"));
        assertFalse(PostDetailHelper.canReport("", "uid_owner"));
    }

    @Test
    public void buildShareText_includesTitleAndCommunityWithoutFakeUrl() {
        Post post = new Post();
        post.setTitle("Ôn tập CTDL & GT");
        post.setCommunitySlug("ute-cntt");
        post.setContent("Tổng hợp đề thi và bài tập cây nhị phân.");

        String text = PostDetailHelper.buildShareText(post);
        assertTrue(text.contains("Ôn tập CTDL & GT"));
        assertTrue(text.contains("c/ute-cntt"));
        assertFalse(text.contains("http://"));
        assertFalse(text.contains("https://"));
    }
}
