package com.ute.connect.feature.account.auth;

import com.ute.connect.core.ui.BasePlaceholderFragment;

public class ForgotPasswordFragment extends BasePlaceholderFragment {
    @Override protected String getScreenTitle() { return "04 · Quên mật khẩu"; }
    @Override protected String getOwnerAndTaskLabel() { return "TV1 · Task T02 · Figma 1:54"; }
    @Override protected String getScreenDescription() { return "Gửi liên kết đặt lại mật khẩu qua FirebaseAuth sendPasswordResetEmail()."; }
}
