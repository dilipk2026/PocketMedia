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

import java.io.InputStream;
import java.util.Map;

public class StreamController {

    public static Response serveMediaStream(Context context, IHTTPSession session, SessionManager.SessionInfo sessionInfo) {
        if (sessionInfo == null || sessionInfo.user == null) {
            return NanoHTTPD.newFixedLengthResponse(Status.UNAUTHORIZED, "application/json", "{\"error\":\"Unauthorized\"}");
        }

        Map<String, String> parms = session.getParms();
        String mediaIdStr = parms.get("id");
        if (mediaIdStr == null || mediaIdStr.trim().isEmpty()) {
            return NanoHTTPD.newFixedLengthResponse(Status.BAD_REQUEST, "application/json", "{\"error\":\"Missing media id\"}");
        }

        long mediaId;
        try {
            mediaId = Long.parseLong(mediaIdStr);
        } catch (NumberFormatException e) {
            return NanoHTTPD.newFixedLengthResponse(Status.BAD_REQUEST, "application/json", "{\"error\":\"Invalid media id\"}");
        }

        AppDatabase db = AppDatabase.getInstance(context);
        MediaEntity media = db.mediaDao().getById(mediaId);
        if (media == null) {
            return NanoHTTPD.newFixedLengthResponse(Status.NOT_FOUND, "application/json", "{\"error\":\"Media file not found\"}");
        }

        // Permission check
        boolean isVideo = "VIDEO".equalsIgnoreCase(media.mediaType);
        String requiredPerm = isVideo ? AccessPolicy.STREAM_VIDEOS : AccessPolicy.VIEW_PHOTOS;
        if (!PermissionManager.hasPermission(context, sessionInfo.user, requiredPerm)) {
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "application/json", "{\"error\":\"Permission denied\"}");
        }

        // Folder access check
        if (!AccessControlManager.canAccessMedia(context, sessionInfo.user, media)) {
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "application/json", "{\"error\":\"Folder access denied\"}");
        }

        Uri uri = Uri.parse(media.documentUri);
        long fileLength = media.size;
        String mimeType = media.mimeType != null ? media.mimeType : (isVideo ? "video/mp4" : "image/jpeg");

        Map<String, String> headers = session.getHeaders();
        String rangeHeader = headers.get("range");
        if (rangeHeader == null) {
            rangeHeader = headers.get("Range");
        }

        try {
            if (rangeHeader != null && rangeHeader.startsWith("bytes=")) {
                String rangeValue = rangeHeader.substring(6).trim();
                long start = 0;
                long end = fileLength - 1;

                int minusIndex = rangeValue.indexOf('-');
                if (minusIndex != -1) {
                    String startStr = rangeValue.substring(0, minusIndex).trim();
                    String endStr = rangeValue.substring(minusIndex + 1).trim();

                    if (!startStr.isEmpty()) {
                        start = Long.parseLong(startStr);
                    }
                    if (!endStr.isEmpty()) {
                        end = Long.parseLong(endStr);
                    }
                }

                if (start >= fileLength) {
                    Response res = NanoHTTPD.newFixedLengthResponse(Status.RANGE_NOT_SATISFIABLE, "text/plain", "");
                    res.addHeader("Content-Range", "bytes */" + fileLength);
                    return res;
                }

                if (end >= fileLength) {
                    end = fileLength - 1;
                }

                long contentLength = (end - start) + 1;

                InputStream is = context.getContentResolver().openInputStream(uri);
                if (is == null) {
                    return NanoHTTPD.newFixedLengthResponse(Status.NOT_FOUND, "text/plain", "Cannot open stream");
                }

                long remaining = start;
                byte[] skipBuf = new byte[16384];
                while (remaining > 0) {
                    long skipped = is.skip(remaining);
                    if (skipped > 0) {
                        remaining -= skipped;
                    } else {
                        int readBytes = is.read(skipBuf, 0, (int) Math.min(skipBuf.length, remaining));
                        if (readBytes <= 0) {
                            break; // EOF reached
                        }
                        remaining -= readBytes;
                    }
                }

                BandwidthMonitor.recordTransferredBytes(contentLength);

                Response res = NanoHTTPD.newFixedLengthResponse(Status.PARTIAL_CONTENT, mimeType, is, contentLength);
                res.addHeader("Content-Range", "bytes " + start + "-" + end + "/" + fileLength);
                res.addHeader("Accept-Ranges", "bytes");
                res.addHeader("Cache-Control", "no-cache");
                return res;
            } else {
                // Full content request
                InputStream is = context.getContentResolver().openInputStream(uri);
                if (is == null) {
                    return NanoHTTPD.newFixedLengthResponse(Status.NOT_FOUND, "text/plain", "Cannot open stream");
                }

                BandwidthMonitor.recordTransferredBytes(fileLength);

                Response res = NanoHTTPD.newFixedLengthResponse(Status.OK, mimeType, is, fileLength);
                res.addHeader("Accept-Ranges", "bytes");
                return res;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return NanoHTTPD.newFixedLengthResponse(Status.INTERNAL_ERROR, "text/plain", "Error streaming media: " + e.getMessage());
        }
    }
}
