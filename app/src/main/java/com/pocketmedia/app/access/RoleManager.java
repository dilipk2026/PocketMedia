package com.pocketmedia.app.access;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class RoleManager {
    public static final String ROLE_ADMIN = "ADMINISTRATOR";
    public static final String ROLE_USER = "USER";
    public static final String ROLE_GUEST = "GUEST";
    public static final String ROLE_BLOCKED = "BLOCKED";

    public static List<String> getDefaultPermissionsForRole(String role) {
        if (role == null) return Collections.emptyList();
        switch (role.toUpperCase()) {
            case ROLE_ADMIN:
                return AccessPolicy.ALL_PERMISSIONS;
            case ROLE_USER:
                return Arrays.asList(
                        AccessPolicy.VIEW_PHOTOS,
                        AccessPolicy.VIEW_VIDEOS,
                        AccessPolicy.STREAM_VIDEOS,
                        AccessPolicy.DOWNLOAD_FILES,
                        AccessPolicy.DOWNLOAD_MULTIPLE,
                        AccessPolicy.DOWNLOAD_ZIP,
                        AccessPolicy.BROWSE_FOLDERS,
                        AccessPolicy.SEARCH_MEDIA,
                        AccessPolicy.VIEW_THUMBNAILS,
                        AccessPolicy.VIEW_FILE_DETAILS
                );
            case ROLE_GUEST:
                return Arrays.asList(
                        AccessPolicy.VIEW_PHOTOS,
                        AccessPolicy.VIEW_VIDEOS,
                        AccessPolicy.STREAM_VIDEOS,
                        AccessPolicy.VIEW_THUMBNAILS,
                        AccessPolicy.VIEW_FILE_DETAILS
                );
            case ROLE_BLOCKED:
            default:
                return new ArrayList<>();
        }
    }
}
