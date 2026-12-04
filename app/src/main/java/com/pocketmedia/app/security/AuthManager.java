package com.pocketmedia.app.security;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Looper;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.DeviceDao;
import com.pocketmedia.app.database.DeviceEntity;
import com.pocketmedia.app.database.UserDao;
import com.pocketmedia.app.database.UserEntity;

public class AuthManager {

    private static final String PREF_NAME = "pocketmedia_admin_security";
    private static final String KEY_PASS_HASH = "admin_password_hash";
    private static final String KEY_PASS_SALT = "admin_password_salt";

    public static synchronized boolean setOwnerPassword(Context context, String newPassword) {
        if (newPassword == null || newPassword.trim().length() < 4) {
            return false;
        }

        String salt = PasswordManager.generateSalt();
        String hash = PasswordManager.hashPassword(newPassword.trim(), salt);
        if (hash == null) return false;

        // 1. Persist in SharedPreferences (Primary Fast Backup)
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit()
                .putString(KEY_PASS_HASH, hash)
                .putString(KEY_PASS_SALT, salt)
                .apply();

        // 2. Persist in Room Database asynchronously if on main thread
        Runnable dbTask = () -> {
            AppDatabase db = AppDatabase.getInstance(context);
            UserDao userDao = db.userDao();
            UserEntity owner = userDao.getOwner();
            long now = System.currentTimeMillis();

            if (owner == null) {
                owner = new UserEntity("Owner", "OWNER", "ACTIVE", hash, salt, now, now);
                userDao.insert(owner);
            } else {
                owner.passwordHash = hash;
                owner.salt = salt;
                owner.updatedAt = now;
                userDao.update(owner);
            }
        };

        if (Looper.myLooper() == Looper.getMainLooper()) {
            AppDatabase.databaseWriteExecutor.execute(dbTask);
        } else {
            dbTask.run();
        }

        return true;
    }

    public static synchronized boolean hasOwnerPassword(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String prefHash = prefs.getString(KEY_PASS_HASH, null);
        String prefSalt = prefs.getString(KEY_PASS_SALT, null);

        if (prefHash != null && !prefHash.isEmpty()) {
            // Fast return from SharedPreferences without main thread database query
            if (Looper.myLooper() != Looper.getMainLooper()) {
                AppDatabase db = AppDatabase.getInstance(context);
                UserDao userDao = db.userDao();
                UserEntity owner = userDao.getOwner();
                if (owner != null && (owner.passwordHash == null || owner.passwordHash.isEmpty())) {
                    owner.passwordHash = prefHash;
                    owner.salt = prefSalt;
                    owner.updatedAt = System.currentTimeMillis();
                    userDao.update(owner);
                }
            }
            return true;
        }

        if (Looper.myLooper() == Looper.getMainLooper()) {
            return false;
        }

        AppDatabase db = AppDatabase.getInstance(context);
        UserDao userDao = db.userDao();
        UserEntity owner = userDao.getOwner();

        return owner != null && owner.passwordHash != null && !owner.passwordHash.isEmpty();
    }

    public static String loginWithPassword(Context context, String password, String deviceLabel, String fingerprint, String clientIp, String deviceType) {
        if (SecurityManager.isIpLockedOut(clientIp)) {
            return null;
        }

        // Ensure owner state is synchronized
        boolean hasPassword = hasOwnerPassword(context);

        AppDatabase db = AppDatabase.getInstance(context);
        UserDao userDao = db.userDao();
        UserEntity owner = userDao.getOwner();

        if (!hasPassword) {
            // Initial setup mode: restrict remote setting of admin password over HTTP
            boolean isLocalClient = clientIp != null && (clientIp.equals("127.0.0.1") || clientIp.equals("::1") || clientIp.equalsIgnoreCase("localhost"));
            if (isLocalClient && password != null && password.trim().length() >= 4) {
                setOwnerPassword(context, password.trim());
                owner = userDao.getOwner();
            } else {
                // Reject remote password initialization
                return null;
            }
        } else {
            SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            String storedHash = (owner != null && owner.passwordHash != null) ? owner.passwordHash : prefs.getString(KEY_PASS_HASH, null);
            String storedSalt = (owner != null && owner.salt != null) ? owner.salt : prefs.getString(KEY_PASS_SALT, null);

            boolean valid = PasswordManager.verifyPassword(password, storedHash, storedSalt);
            if (!valid) {
                SecurityManager.recordFailedAttempt(clientIp);
                return null;
            }
        }

        if (owner == null) {
            owner = userDao.getOwner();
        }

        long ownerId;
        if (owner != null) {
            ownerId = owner.id;
        } else {
            long now = System.currentTimeMillis();
            UserEntity newOwner = new UserEntity("Owner", "OWNER", "ACTIVE", null, null, now, now);
            ownerId = userDao.insert(newOwner);
        }

        SecurityManager.resetFailedAttempts(clientIp);
        long deviceId = getOrCreateDevice(context, ownerId, deviceLabel, fingerprint, clientIp, deviceType);
        return SessionManager.createSession(context, deviceId);
    }

    private static long getOrCreateDevice(Context context, long userId, String deviceLabel, String fingerprint, String clientIp, String deviceType) {
        AppDatabase db = AppDatabase.getInstance(context);
        DeviceDao deviceDao = db.deviceDao();

        String safeFingerprint = (fingerprint != null && !fingerprint.isEmpty()) ? fingerprint : ("fp_" + clientIp);
        String safeLabel = (deviceLabel != null && !deviceLabel.isEmpty()) ? deviceLabel : ("Device " + clientIp);

        DeviceEntity existing = deviceDao.getByFingerprint(safeFingerprint);
        long now = System.currentTimeMillis();
        if (existing != null) {
            existing.lastIp = clientIp;
            existing.lastActive = now;
            if (deviceLabel != null && !deviceLabel.isEmpty()) {
                existing.deviceLabel = deviceLabel;
            }
            deviceDao.update(existing);
            return existing.id;
        } else {
            DeviceEntity newDevice = new DeviceEntity(
                    userId,
                    safeLabel,
                    safeFingerprint,
                    deviceType != null ? deviceType : "Web Browser",
                    clientIp,
                    now,
                    now,
                    false
            );
            return deviceDao.insert(newDevice);
        }
    }

    public static void blockDevice(Context context, long deviceId) {
        AppDatabase db = AppDatabase.getInstance(context);
        DeviceDao deviceDao = db.deviceDao();
        DeviceEntity device = deviceDao.getById(deviceId);
        if (device != null) {
            device.isBlocked = true;
            deviceDao.update(device);
            SessionManager.revokeAllForDevice(context, deviceId);
        }
    }

    public static void unblockDevice(Context context, long deviceId) {
        AppDatabase db = AppDatabase.getInstance(context);
        DeviceDao deviceDao = db.deviceDao();
        DeviceEntity device = deviceDao.getById(deviceId);
        if (device != null) {
            device.isBlocked = false;
            deviceDao.update(device);
        }
    }

    public static void blockUser(Context context, long userId) {
        AppDatabase db = AppDatabase.getInstance(context);
        UserDao userDao = db.userDao();
        UserEntity user = userDao.getById(userId);
        if (user != null && !"OWNER".equalsIgnoreCase(user.role)) {
            user.status = "BLOCKED";
            user.updatedAt = System.currentTimeMillis();
            userDao.update(user);

            // Revoke all sessions for all devices owned by this user
            AppDatabase.databaseWriteExecutor.execute(() -> {
                for (DeviceEntity d : db.deviceDao().getAllDevicesSync()) {
                    if (d.userId == userId) {
                        SessionManager.revokeAllForDevice(context, d.id);
                    }
                }
            });
        }
    }

    public static void unblockUser(Context context, long userId) {
        AppDatabase db = AppDatabase.getInstance(context);
        UserDao userDao = db.userDao();
        UserEntity user = userDao.getById(userId);
        if (user != null) {
            user.status = "ACTIVE";
            user.updatedAt = System.currentTimeMillis();
            userDao.update(user);
        }
    }
}
