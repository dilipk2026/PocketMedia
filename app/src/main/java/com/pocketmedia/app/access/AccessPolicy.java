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
            VIEW_FILE_DETAILS
    );
}
