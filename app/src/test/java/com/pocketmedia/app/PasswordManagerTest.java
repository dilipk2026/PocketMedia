package com.pocketmedia.app;

import com.pocketmedia.app.security.PasswordManager;

import org.junit.Test;

import static org.junit.Assert.*;

public class PasswordManagerTest {

    @Test
    public void testPasswordHashingAndVerification() {
        String salt = PasswordManager.generateSalt();
        assertNotNull(salt);

        String password = "SecretPassword123!";
        String hash = PasswordManager.hashPassword(password, salt);
        assertNotNull(hash);

        assertTrue(PasswordManager.verifyPassword(password, hash, salt));
        assertFalse(PasswordManager.verifyPassword("WrongPassword", hash, salt));
    }
}
