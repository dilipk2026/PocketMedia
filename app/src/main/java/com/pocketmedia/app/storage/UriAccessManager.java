package com.pocketmedia.app.storage;

import android.content.Context;
import android.content.Intent;
import android.content.UriPermission;
import android.net.Uri;

import androidx.documentfile.provider.DocumentFile;

import java.util.List;

public class UriAccessManager {

    public static void takePersistablePermission(Context context, Uri uri) {
        if (uri == null) return;
        try {
            int takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
            context.getContentResolver().takePersistableUriPermission(uri, takeFlags);
        } catch (SecurityException e) {
            e.printStackTrace();
        }
    }

    public static boolean isUriAccessible(Context context, Uri uri) {
        if (uri == null) return false;
        try {
            DocumentFile docFile = DocumentFile.fromTreeUri(context, uri);
            return docFile != null && docFile.exists() && docFile.canRead();
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean hasPersistedPermission(Context context, Uri uri) {
        if (uri == null) return false;
        List<UriPermission> persistedPermissions = context.getContentResolver().getPersistedUriPermissions();
        for (UriPermission permission : persistedPermissions) {
            if (permission.getUri().equals(uri) && permission.isReadPermission()) {
                return true;
            }
        }
        return false;
    }

    public static void releasePersistablePermission(Context context, Uri uri) {
        if (uri == null) return;
        try {
            int flags = Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
            context.getContentResolver().releasePersistableUriPermission(uri, flags);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
