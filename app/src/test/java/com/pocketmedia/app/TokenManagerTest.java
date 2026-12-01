package com.pocketmedia.app;

import com.pocketmedia.app.security.TokenManager;

import org.junit.Test;

import static org.junit.Assert.*;

public class TokenManagerTest {

    @Test
    public void testTokenGenerationAndHashing() {
        String token = TokenManager.generateToken();
        assertNotNull(token);

        String hash = TokenManager.hashToken(token);
        assertNotNull(hash);
    }
}
