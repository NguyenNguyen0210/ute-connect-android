package com.ute.connect.feature.social.feed;

import com.ute.connect.core.ui.BasePlaceholderFragment;

public class HomeFeedFragment extends BasePlaceholderFragment {
    @Override protected String getScreenTitle() { return "Bảng tin"; }
    @Override protected String getOwnerAndTaskLabel() { return "TV2 · Task T04 · Figma 1:103"; }
    @Override protected String getScreenDescription() { return "Bảng tin 3 tab lọc (Dành cho bạn / Đang theo dõi / Mới nhất), PostAdapter, upvote/lưu và tìm kiếm."; }
    @Override protected boolean showBackButton() { return false; }
    @Override protected boolean showBrandLogo() { return true; }
}
