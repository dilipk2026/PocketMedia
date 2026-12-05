package com.pocketmedia.app.security;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.util.Base64;
import java.util.Arrays;

public class PasswordManager {

    private static final int SALT_BYTES = 16;
    private static final int ITERATIONS = 100000; // Increased for modern security
    private static final int KEY_LENGTH_BITS = 256;
    private static final String CURRENT_VERSION = "v1";

    public static String generateSalt() {
        SecureRandom random = new SecureRandom();
        byte[] salt = new byte[SALT_BYTES];
        random.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    public static String hashPassword(String password, String salt) {
        return hashPassword(password, salt, ITERATIONS, CURRENT_VERSION);
    }

    public static String hashPassword(String password, String salt, int iterations, String version) {
        if (password == null || salt == null) return null;
        try {
            byte[] saltBytes = Base64.getDecoder().decode(salt);
            KeySpec spec = new PBEKeySpec(password.toCharArray(), saltBytes, iterations, KEY_LENGTH_BITS);
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] hash = factory.generateSecret(spec).getEncoded();
            return version + "$" + iterations + "$" + Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new RuntimeException("Password hashing failed. PBKDF2 must be supported.", e);
        }
    }

    public static boolean verifyPassword(String password, String storedHash, String salt) {
        if (password == null || storedHash == null || salt == null) {
            return false;
        }
        
        // Check if legacy unversioned hash
        if (!storedHash.contains("$")) {
             try {
                // Fallback to exactly what the legacy method did
                byte[] saltBytes = Base64.getDecoder().decode(salt);
                KeySpec spec = new PBEKeySpec(password.toCharArray(), saltBytes, 10000, 256);
                SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
                byte[] hash = factory.generateSecret(spec).getEncoded();
                String calculatedLegacy = Base64.getEncoder().encodeToString(hash);
                return MessageDigest.isEqual(calculatedLegacy.getBytes(), storedHash.getBytes());
            } catch (Exception e) {
                // Check if it was downgraded to SHA-256 in the old version
                try {
                    MessageDigest digest = MessageDigest.getInstance("SHA-256");
                    digest.update(salt.getBytes());
                    byte[] hash = digest.digest(password.getBytes());
                    String calculatedSha = Base64.getEncoder().encodeToString(hash);
                    return MessageDigest.isEqual(calculatedSha.getBytes(), storedHash.getBytes());
                } catch (Exception ex) {
                    return false;
                }
            }
        }
        
        // Versioned hash parsing
        String[] parts = storedHash.split("\\$");
        if (parts.length != 3) return false;
        String version = parts[0];
        int iterations;
        try {
            iterations = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return false;
        }
        String calculatedHash = hashPassword(password, salt, iterations, version);
        if (calculatedHash == null) return false;
        
        return MessageDigest.isEqual(calculatedHash.getBytes(), storedHash.getBytes());
    }
}
