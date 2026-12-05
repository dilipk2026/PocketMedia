package com.pocketmedia.app.access;

import android.content.Context;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.FolderAccessDao;
import com.pocketmedia.app.database.FolderEntity;
import com.pocketmedia.app.database.MediaEntity;
import com.pocketmedia.app.database.UserEntity;

import java.util.List;

public class AccessControlManager {

    public static boolean canAccessMedia(Context context, UserEntity user, MediaEntity media) {
        if (user == null || media == null || "BLOCKED".equalsIgnoreCase(user.status)) {
            return false;
        }

        if (RoleManager.ROLE_ADMIN.equalsIgnoreCase(user.role)) {
            return true;
        }

        return canAccessFolder(context, user, media.folderId);
    }

    public static boolean canAccessFolder(Context context, UserEntity user, long folderId) {
        if (user == null || "BLOCKED".equalsIgnoreCase(user.status)) {
            return false;
        }

        if (RoleManager.ROLE_ADMIN.equalsIgnoreCase(user.role)) {
            return true;
        }

        AppDatabase db = AppDatabase.getInstance(context);
        FolderAccessDao folderAccessDao = db.folderAccessDao();

        Boolean isAllowed = folderAccessDao.isFolderAllowedSync(user.id, folderId);
        
        // If explicitly set, respect the setting
        if (isAllowed != null) {
            return isAllowed;
        }

        // Guests only get access to explicitly shared media, so default is false for Guests
        if (RoleManager.ROLE_GUEST.equalsIgnoreCase(user.role)) {
            return false;
        }

        // For Users, if not explicitly set, default to allowed for enabled folders unless restricted
        FolderEntity folder = db.folderDao().getById(folderId);
        return folder != null && folder.isEnabled;
    }

    public static List<Long> getAllowedFolderIds(Context context, UserEntity user) {
        AppDatabase db = AppDatabase.getInstance(context);
        if (user == null || "BLOCKED".equalsIgnoreCase(user.status)) {
            return java.util.Collections.emptyList();
        }

        if (RoleManager.ROLE_ADMIN.equalsIgnoreCase(user.role)) {
            List<FolderEntity> folders = db.folderDao().getEnabledFoldersSync();
            List<Long> ids = new java.util.ArrayList<>();
            for (FolderEntity f : folders) {
                ids.add(f.id);
            }
            return ids;
        }

        List<Long> allowedIds = db.folderAccessDao().getAllowedFolderIdsForUserSync(user.id);
        
        // If user is a regular User, they also get access to all enabled folders by default
        if (RoleManager.ROLE_USER.equalsIgnoreCase(user.role)) {
            List<FolderEntity> folders = db.folderDao().getEnabledFoldersSync();
            for (FolderEntity f : folders) {
                Boolean isExplicit = db.folderAccessDao().isFolderAllowedSync(user.id, f.id);
                if ((isExplicit == null || isExplicit) && !allowedIds.contains(f.id)) {
                    allowedIds.add(f.id);
                }
            }
        }
        
        return allowedIds;
    }
}
