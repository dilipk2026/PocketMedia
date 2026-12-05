package com.pocketmedia.app.security;

import android.content.Context;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.DeviceDao;
import com.pocketmedia.app.database.DeviceEntity;
import com.pocketmedia.app.database.SessionDao;
import com.pocketmedia.app.database.SessionEntity;
import com.pocketmedia.app.database.UserDao;
import com.pocketmedia.app.database.UserEntity;

public class SessionManager {

    private static final long SESSION_EXPIRATION_MS = 30L * 24 * 60 * 60 * 1000; // 30 days

    public static class SessionInfo {
        public UserEntity user;
        public DeviceEntity device;
        public SessionEntity session;

        public SessionInfo(UserEntity user, DeviceEntity device, SessionEntity session) {
            this.user = user;
            this.device = device;
            this.session = session;
        }
    }

    public static String createSession(Context context, long deviceId) {
        AppDatabase db = AppDatabase.getInstance(context);
        SessionDao sessionDao = db.sessionDao();

        String rawToken = TokenManager.generateToken();
        String tokenHash = TokenManager.hashToken(rawToken);

        long now = System.currentTimeMillis();
        long expiresAt = now + SESSION_EXPIRATION_MS;

        SessionEntity session = new SessionEntity(deviceId, tokenHash, now, expiresAt, false);
        sessionDao.insert(session);

        return rawToken;
    }

    public static SessionInfo validateToken(Context context, String rawToken) {
        if (rawToken == null || rawToken.trim().isEmpty()) {
            return null;
        }
        AppDatabase db = AppDatabase.getInstance(context);
        SessionDao sessionDao = db.sessionDao();
        DeviceDao deviceDao = db.deviceDao();
        UserDao userDao = db.userDao();

        String tokenHash = TokenManager.hashToken(rawToken);
        long now = System.currentTimeMillis();

        SessionEntity session = sessionDao.getValidSessionByTokenHash(tokenHash, now);
        if (session == null) {
            return null;
        }

        DeviceEntity device = deviceDao.getById(session.deviceId);
        if (device == null || device.isBlocked) {
            return null;
        }

        UserEntity user = userDao.getById(device.userId);
        if (user == null || "BLOCKED".equalsIgnoreCase(user.status)) {
            return null;
        }

        // Update device last active if more than 5 minutes have passed
        if (now - device.lastActive > 5 * 60 * 1000) {
            device.lastActive = now;
            db.databaseWriteExecutor.execute(() -> deviceDao.update(device));
        }

        return new SessionInfo(user, device, session);
    }

    public static void revokeSession(Context context, long sessionId) {
        AppDatabase db = AppDatabase.getInstance(context);
        db.sessionDao().revokeSession(sessionId);
    }

    public static void revokeAllForDevice(Context context, long deviceId) {
        AppDatabase db = AppDatabase.getInstance(context);
        db.sessionDao().revokeAllForDevice(deviceId);
    }
}
