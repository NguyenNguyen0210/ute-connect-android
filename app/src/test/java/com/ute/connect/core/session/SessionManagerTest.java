package com.ute.connect.core.session;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SessionManagerTest {

    @Test
    public void devBypassAuth_isDisabledForSubmission() {
        assertFalse(SessionManager.DEV_BYPASS_AUTH);
    }

    @Test
    public void unauthenticated_whenBypassDisabled_returnsNotLoggedInAndEmptyUid() {
        assertFalse(SessionManager.isSessionLoggedIn(false, false, false));
        assertFalse(SessionManager.shouldClearStaleAnonymousSession(false, false, false));
        assertEquals("", SessionManager.resolveUid(false, null, false));
        assertEquals("", SessionManager.resolveDisplayName(false, null, false));
        assertEquals("", SessionManager.resolveEmail(false, null, false));
    }

    @Test
    public void anonymousUser_whenBypassDisabled_isRejectedAndFlaggedForCleanup() {
        assertFalse(SessionManager.isSessionLoggedIn(false, true, true));
        assertTrue(SessionManager.shouldClearStaleAnonymousSession(false, true, true));
        assertEquals("", SessionManager.resolveUid(false, "anon_uid_123", true));
        assertEquals("", SessionManager.resolveDisplayName(false, "Anon", true));
        assertEquals("", SessionManager.resolveEmail(false, "anon@example.com", true));
    }

    @Test
    public void realUser_whenBypassDisabled_isLoggedInAndPreserved() {
        assertTrue(SessionManager.isSessionLoggedIn(false, true, false));
        assertFalse(SessionManager.shouldClearStaleAnonymousSession(false, true, false));
        assertEquals("real_uid_42", SessionManager.resolveUid(false, "real_uid_42", false));
        assertEquals("Nguyen Van A", SessionManager.resolveDisplayName(false, "Nguyen Van A", false));
        assertEquals("22110042@student.hcmute.edu.vn",
                SessionManager.resolveEmail(false, "22110042@student.hcmute.edu.vn", false));
    }

    @Test
    public void startDestination_routesIncompleteVerificationAndOnboardingCorrectly() {
        assertEquals(SessionManager.StartDestination.LOGIN,
                SessionManager.resolveStartDestination(false, false, false));
        assertEquals(SessionManager.StartDestination.VERIFY_EMAIL,
                SessionManager.resolveStartDestination(true, false, false));
        assertEquals(SessionManager.StartDestination.ONBOARDING,
                SessionManager.resolveStartDestination(true, true, false));
        assertEquals(SessionManager.StartDestination.HOME,
                SessionManager.resolveStartDestination(true, true, true));
    }

    @Test
    public void buildDeviceSessionId_preservesExistingAndGeneratesDistinctPrefix() {
        assertEquals("dev_existing_123",
                SessionManager.buildDeviceSessionId("dev_existing_123", "abcd-1234"));
        String generated = SessionManager.buildDeviceSessionId(null, "12345678-90ab-cdef-1234-567890abcdef");
        assertTrue(generated.startsWith("dev_"));
        assertNotEquals("session_current", generated);
    }
}
