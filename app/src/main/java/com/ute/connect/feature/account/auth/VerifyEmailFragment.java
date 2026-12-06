package com.ute.connect.feature.account.auth;

import com.ute.connect.core.ui.BasePlaceholderFragment;

public class VerifyEmailFragment extends BasePlaceholderFragment {
    @Override protected String getScreenTitle() { return "03 · Xác minh email"; }
    @Override protected String getOwnerAndTaskLabel() { return "TV1 · Task T02 · Figma 1:37"; }
    @Override protected String getScreenDescription() { return "6 ô OTP + đếm ngược 60s + đổi email + xác minh hybrid (Firebase link hoặc OTP Firestore)."; }
}
