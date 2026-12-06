package com.ute.connect.feature.social.profile;

import com.ute.connect.core.ui.BasePlaceholderFragment;

public class ProfileFragment extends BasePlaceholderFragment {
    @Override protected String getScreenTitle() { return "Trang cá nhân"; }
    @Override protected String getOwnerAndTaskLabel() { return "TV2 · Task T08 · Figma 1:425"; }
    @Override protected String getScreenDescription() { return "Hồ sơ cá nhân, thống kê bài viết/bình luận, 2 tab Bài viết/Bình luận, nút Sửa hồ sơ & Cài đặt."; }
    @Override protected boolean showBackButton() { return false; }
}
