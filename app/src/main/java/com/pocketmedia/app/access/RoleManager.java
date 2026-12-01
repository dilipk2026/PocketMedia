package com.pocketmedia.app.access;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class RoleManager {
    public static final String ROLE_OWNER = "OWNER";
    public static final String ROLE_VIEWER = "VIEWER";
    public static final String ROLE_DOWNLOADER = "DOWNLOADER";
    public static final String ROLE_CUSTOM = "CUSTOM";
    public static final String ROLE_BLOCKED = "BLOCKED";

    public static List<String> getDefaultPermissionsForRole(String role) {
        if (role == null) return Collections.emptyList();
        switch (role.toUpperCase()) {
            case ROLE_OWNER:
                return AccessPolicy.ALL_PERMISSIONS;
            case ROLE_DOWNLOADER:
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
            case ROLE_VIEWER:
                return Arrays.asList(
                        AccessPolicy.VIEW_PHOTOS,
                        AccessPolicy.VIEW_VIDEOS,
                        AccessPolicy.STREAM_VIDEOS,
                        AccessPolicy.BROWSE_FOLDERS,
                        AccessPolicy.SEARCH_MEDIA,
                        AccessPolicy.VIEW_THUMBNAILS,
                        AccessPolicy.VIEW_FILE_DETAILS
                );
            case ROLE_BLOCKED:
            case ROLE_CUSTOM:
            default:
                return new ArrayList<>();
        }
    }
}
