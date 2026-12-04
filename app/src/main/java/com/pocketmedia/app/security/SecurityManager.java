package com.pocketmedia.app.security;

import java.io.File;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class SecurityManager {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final long LOCKOUT_DURATION_MS = 15 * 60 * 1000; // 15 minutes

    private static final Map<String, Integer> failedAttemptsMap = new ConcurrentHashMap<>();
    private static final Map<String, Long> lockoutMap = new ConcurrentHashMap<>();

    public static boolean isIpLockedOut(String ipAddress) {
        if (ipAddress == null) return false;
        Long lockoutTime = lockoutMap.get(ipAddress);
        if (lockoutTime != null) {
            if (System.currentTimeMillis() < lockoutTime) {
                return true;
            } else {
                lockoutMap.remove(ipAddress);
                failedAttemptsMap.remove(ipAddress);
            }
        }
        return false;
    }

    public static void recordFailedAttempt(String ipAddress) {
        if (ipAddress == null) return;
        int attempts = failedAttemptsMap.getOrDefault(ipAddress, 0) + 1;
        failedAttemptsMap.put(ipAddress, attempts);
        if (attempts >= MAX_FAILED_ATTEMPTS) {
            lockoutMap.put(ipAddress, System.currentTimeMillis() + LOCKOUT_DURATION_MS);
        }
    }

    public static void resetFailedAttempts(String ipAddress) {
        if (ipAddress == null) return;
        failedAttemptsMap.remove(ipAddress);
        lockoutMap.remove(ipAddress);
    }

    public static boolean isPathTraversalSafe(String path) {
        if (path == null || path.trim().isEmpty()) return false;
        String decodedPath = path;
        try {
            decodedPath = java.net.URLDecoder.decode(path, java.nio.charset.StandardCharsets.UTF_8.name());
        } catch (Exception ignored) {
        }
        if (decodedPath.contains("..") || decodedPath.contains("./") || decodedPath.contains(".\\") || decodedPath.contains("~")) {
            return false;
        }
        try {
            String canonicalPath = new File(decodedPath).getCanonicalPath();
            return !canonicalPath.contains("..");
        } catch (Exception e) {
            return false;
        }
    }
}
