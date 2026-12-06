package com.ute.connect.feature.account.auth;

import com.ute.connect.core.ui.BasePlaceholderFragment;

public class OnboardingFragment extends BasePlaceholderFragment {
    @Override protected String getScreenTitle() { return "06 · Khởi tạo hồ sơ"; }
    @Override protected String getOwnerAndTaskLabel() { return "TV1 · Task T01 · Figma 1:81"; }
    @Override protected String getScreenDescription() { return "Chọn khoa/ngành học & cộng đồng đề xuất, lưu vào users/{uid} rồi mở Trang chủ."; }
    @Override protected boolean showBackButton() { return false; }
}
