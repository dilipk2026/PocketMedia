package com.pocketmedia.app.server;

import android.content.Context;
import android.net.Uri;

import com.pocketmedia.app.access.AccessControlManager;
import com.pocketmedia.app.access.AccessPolicy;
import com.pocketmedia.app.access.PermissionManager;
import com.pocketmedia.app.analytics.BandwidthMonitor;
import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.MediaEntity;
import com.pocketmedia.app.security.SessionManager;

import fi.iki.elonen.NanoHTTPD;
import fi.iki.elonen.NanoHTTPD.IHTTPSession;
import fi.iki.elonen.NanoHTTPD.Response;
import fi.iki.elonen.NanoHTTPD.Response.Status;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.util.ArrayList;
import java.util.List;

import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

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
            res.addHeader("Content-Length", String.valueOf(media.size));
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

        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ZipOutputStream zos = new ZipOutputStream(baos);

            byte[] buffer = new byte[8192];
            for (MediaEntity media : mediaList) {
                Uri uri = Uri.parse(media.documentUri);
                InputStream is = context.getContentResolver().openInputStream(uri);
                if (is != null) {
                    String entryName = media.displayName.replaceAll("[^a-zA-Z0-9._-]", "_");
                    zos.putNextEntry(new ZipEntry(entryName));
                    int len;
                    while ((len = is.read(buffer)) > 0) {
                        zos.write(buffer, 0, len);
                        BandwidthMonitor.recordTransferredBytes(len);
                    }
                    zos.closeEntry();
                    is.close();
                }
            }
            zos.finish();
            zos.close();

            byte[] zipData = baos.toByteArray();
            ByteArrayInputStream bais = new ByteArrayInputStream(zipData);

            Response res = NanoHTTPD.newFixedLengthResponse(Status.OK, "application/zip", bais, zipData.length);
            res.addHeader("Content-Disposition", "attachment; filename=\"PocketMedia_Archive.zip\"");
            res.addHeader("Content-Length", String.valueOf(zipData.length));
            return res;
        } catch (Exception e) {
            e.printStackTrace();
            return NanoHTTPD.newFixedLengthResponse(Status.INTERNAL_ERROR, "text/plain", "Error generating ZIP archive");
        }
    }
}
