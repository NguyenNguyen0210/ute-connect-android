package com.ute.connect.feature.account.auth;

import com.ute.connect.core.ui.BasePlaceholderFragment;

public class LoginFragment extends BasePlaceholderFragment {
    @Override protected String getScreenTitle() { return "01 · Đăng nhập"; }
    @Override protected String getOwnerAndTaskLabel() { return "TV1 · Task T01 · Figma 1:2"; }
    @Override protected String getScreenDescription() { return "Đăng nhập Email/Mật khẩu bằng FirebaseAuth, điều hướng Quên mật khẩu & Đăng ký."; }
    @Override protected boolean showBackButton() { return false; }
}
