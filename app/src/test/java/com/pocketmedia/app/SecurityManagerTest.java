package com.pocketmedia.app;

import com.pocketmedia.app.security.SecurityManager;

import org.junit.Test;

import static org.junit.Assert.*;

public class SecurityManagerTest {

    @Test
    public void testPathTraversalProtection() {
        assertFalse(SecurityManager.isPathTraversalSafe("../etc/passwd"));
        assertFalse(SecurityManager.isPathTraversalSafe("./secret.txt"));
        assertFalse(SecurityManager.isPathTraversalSafe("folder/../../secret"));
        assertFalse(SecurityManager.isPathTraversalSafe("%2e%2e%2fsecret.txt"));
        assertTrue(SecurityManager.isPathTraversalSafe("photos/image.jpg"));
    }

    @Test
    public void testIpLockout() {
        String testIp = "192.168.1.99";
        assertFalse(SecurityManager.isIpLockedOut(testIp));

        for (int i = 0; i < 5; i++) {
            SecurityManager.recordFailedAttempt(testIp);
        }

        assertTrue(SecurityManager.isIpLockedOut(testIp));
        SecurityManager.resetFailedAttempts(testIp);
        assertFalse(SecurityManager.isIpLockedOut(testIp));
    }
}
