package com.pocketmedia.app.access;

import android.content.Context;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.PermissionDao;
import com.pocketmedia.app.database.PermissionEntity;
import com.pocketmedia.app.database.UserEntity;

import java.util.List;

public class PermissionManager {

    public static boolean hasPermission(Context context, UserEntity user, String permissionName) {
        if (user == null || permissionName == null || permissionName.isEmpty() || "BLOCKED".equalsIgnoreCase(user.status)) {
            return false; // Default to deny
        }

        if (RoleManager.ROLE_ADMIN.equalsIgnoreCase(user.role)) {
            return true;
        }

        AppDatabase db = AppDatabase.getInstance(context);
        PermissionDao permissionDao = db.permissionDao();

        Boolean explicitAllowed = permissionDao.isPermissionAllowedSync(user.id, permissionName);
        if (explicitAllowed != null) {
            return explicitAllowed;
        }

        // Check role defaults
        List<String> defaultPermissions = RoleManager.getDefaultPermissionsForRole(user.role);
        return defaultPermissions.contains(permissionName);
    }

    public static void setCustomPermission(Context context, long userId, String permissionName, boolean isAllowed) {
        AppDatabase db = AppDatabase.getInstance(context);
        PermissionDao permissionDao = db.permissionDao();
        db.databaseWriteExecutor.execute(() -> {
            PermissionEntity entity = new PermissionEntity(userId, permissionName, isAllowed);
            permissionDao.insertOrUpdate(entity);
        });
    }
}
