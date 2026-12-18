package com.ute.connect.feature.account;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.ute.connect.core.model.User;
import com.ute.connect.core.utils.PasswordStrengthUtils;
import com.ute.connect.core.utils.ValidationUtils;
import com.ute.connect.feature.account.auth.AuthValidator;
import com.ute.connect.feature.account.data.AccountRepository;
import com.ute.connect.feature.account.data.AccountRepository.AuthErrorContext;

import org.junit.Test;

public class AccountAuthLogicTest {

    @Test
    public void mapAuthErrorMessage_returnsVietnameseForInvalidAndExpiredActionCodes() {
        String expiredMsg = AccountRepository.mapAuthErrorMessage(
                "ERROR_EXPIRED_ACTION_CODE", "Expired raw msg", AuthErrorContext.RESET_PASSWORD);
        assertTrue(expiredMsg.contains("hết hạn"));

        String invalidMsg = AccountRepository.mapAuthErrorMessage(
                "ERROR_INVALID_ACTION_CODE", "Invalid raw msg", AuthErrorContext.RESET_PASSWORD);
        assertTrue(invalidMsg.contains("không hợp lệ"));
    }

    @Test
    public void mapAuthErrorMessage_separatesLoginVsRegisterCredentials() {
        String loginErr = AccountRepository.mapAuthErrorMessage(
                "ERROR_WRONG_PASSWORD", null, AuthErrorContext.LOGIN);
        assertTrue(loginErr.contains("Email hoặc mật khẩu"));

        String regErr = AccountRepository.mapAuthErrorMessage(
                "ERROR_INVALID_EMAIL", null, AuthErrorContext.REGISTER);
        assertEquals("Email không hợp lệ.", regErr);
    }

    @Test
    public void userVerification_separatesDemoOtpFromFirebaseEmailVerified() {
        User user = new User("uid_1", "Test Student", "22110001@student.hcmute.edu.vn");
        assertFalse(user.hasCompletedVerification(false));
        assertFalse(user.isEmailVerified());
        assertFalse(user.isDemoOtpVerified());

        user.setDemoOtpVerified(true);
        assertTrue(user.hasCompletedVerification(false));
        assertFalse(user.isEmailVerified());

        User firebaseUser = new User("uid_2", "Verified Student", "22110002@student.hcmute.edu.vn");
        assertTrue(firebaseUser.hasCompletedVerification(true));
    }

    @Test
    public void validatorsAndUtils_validateStudentEmailsAndStrength() {
        assertNotNull(AuthValidator.validateRegisterEmail("student@gmail.com"));
        assertNull(AuthValidator.validateRegisterEmail("22110001@student.hcmute.edu.vn"));
        assertEquals("qa***@student.hcmute.edu.vn",
                ValidationUtils.maskEmail("qa.test@student.hcmute.edu.vn"));
        assertEquals(PasswordStrengthUtils.Strength.STRONG,
                PasswordStrengthUtils.evaluate("UteConnect@2026"));
    }
}
