package com.pocketmedia.app.access;

import java.util.Arrays;
import java.util.List;

public class AccessPolicy {
    public static final String VIEW_PHOTOS = "VIEW_PHOTOS";
    public static final String VIEW_VIDEOS = "VIEW_VIDEOS";
    public static final String STREAM_VIDEOS = "STREAM_VIDEOS";
    public static final String DOWNLOAD_FILES = "DOWNLOAD_FILES";
    public static final String DOWNLOAD_MULTIPLE = "DOWNLOAD_MULTIPLE";
    public static final String DOWNLOAD_ZIP = "DOWNLOAD_ZIP";
    public static final String BROWSE_FOLDERS = "BROWSE_FOLDERS";
    public static final String SEARCH_MEDIA = "SEARCH_MEDIA";
    public static final String VIEW_THUMBNAILS = "VIEW_THUMBNAILS";
    public static final String VIEW_FILE_DETAILS = "VIEW_FILE_DETAILS";
    
    // Administrator permissions
    public static final String MANAGE_USERS = "MANAGE_USERS";
    public static final String MANAGE_DEVICES = "MANAGE_DEVICES";
    public static final String MANAGE_PERMISSIONS = "MANAGE_PERMISSIONS";
    public static final String SERVER_CONFIG = "SERVER_CONFIG";
    public static final String MANAGE_BACKUPS = "MANAGE_BACKUPS";
    public static final String VIEW_LOGS = "VIEW_LOGS";

    public static final List<String> ALL_PERMISSIONS = Arrays.asList(
            VIEW_PHOTOS,
            VIEW_VIDEOS,
            STREAM_VIDEOS,
            DOWNLOAD_FILES,
            DOWNLOAD_MULTIPLE,
            DOWNLOAD_ZIP,
            BROWSE_FOLDERS,
            SEARCH_MEDIA,
            VIEW_THUMBNAILS,
            VIEW_FILE_DETAILS,
            MANAGE_USERS,
            MANAGE_DEVICES,
            MANAGE_PERMISSIONS,
            SERVER_CONFIG,
            MANAGE_BACKUPS,
            VIEW_LOGS
    );
}
