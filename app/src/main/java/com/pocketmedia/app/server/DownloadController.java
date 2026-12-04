package com.pocketmedia.app.server;

import android.content.Context;
import android.net.Uri;

import com.pocketmedia.app.access.AccessControlManager;
import com.pocketmedia.app.access.AccessPolicy;
import com.pocketmedia.app.access.PermissionManager;
import com.pocketmedia.app.analytics.BandwidthMonitor;
import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.MediaEntity;
import com.pocketmedia.app.media.ZipEngine;
import com.pocketmedia.app.security.SessionManager;

import fi.iki.elonen.NanoHTTPD;
import fi.iki.elonen.NanoHTTPD.IHTTPSession;
import fi.iki.elonen.NanoHTTPD.Response;
import fi.iki.elonen.NanoHTTPD.Response.Status;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class DownloadController {

    public static Response serveSingleDownload(Context context, IHTTPSession session, SessionManager.SessionInfo sessionInfo) {
        if (sessionInfo == null || sessionInfo.user == null) {
            return NanoHTTPD.newFixedLengthResponse(Status.UNAUTHORIZED, "application/json", "{\"error\":\"Unauthorized\"}");
        }

        if (!PermissionManager.hasPermission(context, sessionInfo.user, AccessPolicy.DOWNLOAD_FILES)) {
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "application/json", "{\"error\":\"Download permission denied\"}");
        }

        Map<String, String> parms = session.getParms();
        String idStr = parms.get("id");
        if (idStr == null || idStr.trim().isEmpty()) {
            return NanoHTTPD.newFixedLengthResponse(Status.BAD_REQUEST, "application/json", "{\"error\":\"Missing media id\"}");
        }

        long mediaId;
        try {
            mediaId = Long.parseLong(idStr);
        } catch (Exception e) {
            return NanoHTTPD.newFixedLengthResponse(Status.BAD_REQUEST, "application/json", "{\"error\":\"Invalid id\"}");
        }

        AppDatabase db = AppDatabase.getInstance(context);
        MediaEntity media = db.mediaDao().getById(mediaId);
        if (media == null) {
            return NanoHTTPD.newFixedLengthResponse(Status.NOT_FOUND, "application/json", "{\"error\":\"Media not found\"}");
        }

        if (!AccessControlManager.canAccessMedia(context, sessionInfo.user, media)) {
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "application/json", "{\"error\":\"Folder access denied\"}");
        }

        try {
            Uri uri = Uri.parse(media.documentUri);
            InputStream is = context.getContentResolver().openInputStream(uri);
            if (is == null) {
                return NanoHTTPD.newFixedLengthResponse(Status.NOT_FOUND, "text/plain", "Cannot open stream");
            }

            BandwidthMonitor.recordTransferredBytes(media.size);

            Response res = NanoHTTPD.newFixedLengthResponse(Status.OK, media.mimeType != null ? media.mimeType : "application/octet-stream", is, media.size);
            String safeFileName = media.displayName.replaceAll("[^a-zA-Z0-9._-]", "_");
            res.addHeader("Content-Disposition", "attachment; filename=\"" + safeFileName + "\"");
            return res;
        } catch (Exception e) {
            e.printStackTrace();
            return NanoHTTPD.newFixedLengthResponse(Status.INTERNAL_ERROR, "text/plain", "Error downloading file");
        }
    }

    public static Response serveZipDownload(Context context, IHTTPSession session, SessionManager.SessionInfo sessionInfo) {
        if (sessionInfo == null || sessionInfo.user == null) {
            return NanoHTTPD.newFixedLengthResponse(Status.UNAUTHORIZED, "application/json", "{\"error\":\"Unauthorized\"}");
        }

        if (!PermissionManager.hasPermission(context, sessionInfo.user, AccessPolicy.DOWNLOAD_ZIP)) {
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "application/json", "{\"error\":\"ZIP download permission denied\"}");
        }

        Map<String, String> parms = session.getParms();
        String idsParam = parms.get("ids");
        if (idsParam == null || idsParam.trim().isEmpty()) {
            return NanoHTTPD.newFixedLengthResponse(Status.BAD_REQUEST, "application/json", "{\"error\":\"Missing ids parameter\"}");
        }

        String[] idStrings = idsParam.split(",");
        List<Long> ids = new ArrayList<>();
        for (String s : idStrings) {
            try {
                ids.add(Long.parseLong(s.trim()));
            } catch (NumberFormatException ignored) {}
        }

        if (ids.isEmpty()) {
            return NanoHTTPD.newFixedLengthResponse(Status.BAD_REQUEST, "application/json", "{\"error\":\"No valid ids specified\"}");
        }

        AppDatabase db = AppDatabase.getInstance(context);
        List<MediaEntity> mediaList = new ArrayList<>();
        for (Long id : ids) {
            MediaEntity media = db.mediaDao().getById(id);
            if (media != null && AccessControlManager.canAccessMedia(context, sessionInfo.user, media)) {
                mediaList.add(media);
            }
        }

        if (mediaList.isEmpty()) {
            return NanoHTTPD.newFixedLengthResponse(Status.NOT_FOUND, "application/json", "{\"error\":\"No authorized media found\"}");
        }

        File cacheDir = new File(context.getCacheDir(), "zip_archives");
        if (!cacheDir.exists()) {
            cacheDir.mkdirs();
        } else {
            // Clean up old temporary ZIP exports older than 5 minutes
            File[] oldZips = cacheDir.listFiles();
            if (oldZips != null) {
                long cutoff = System.currentTimeMillis() - 5 * 60 * 1000;
                for (File f : oldZips) {
                    if (f.lastModified() < cutoff) {
                        f.delete();
                    }
                }
            }
        }

        File tempZipFile = new File(cacheDir, "pocketmedia_export_" + System.currentTimeMillis() + ".zip");

        try {
            try (FileOutputStream fos = new FileOutputStream(tempZipFile)) {
                ZipEngine.createZipArchive(context, mediaList, fos, null);
            }

            long zipLength = tempZipFile.length();
            BandwidthMonitor.recordTransferredBytes(zipLength);

            InputStream fis = new FileInputStream(tempZipFile) {
                @Override
                public void close() throws java.io.IOException {
                    super.close();
                    if (tempZipFile.exists()) {
                        tempZipFile.delete();
                    }
                }
            };

            Response res = NanoHTTPD.newFixedLengthResponse(Status.OK, "application/zip", fis, zipLength);
            res.addHeader("Content-Disposition", "attachment; filename=\"PocketMedia_Archive.zip\"");
            return res;
        } catch (Exception e) {
            if (tempZipFile.exists()) {
                tempZipFile.delete();
            }
            e.printStackTrace();
            return NanoHTTPD.newFixedLengthResponse(Status.INTERNAL_ERROR, "text/plain", "Error generating ZIP archive: " + e.getMessage());
        }
    }
}
