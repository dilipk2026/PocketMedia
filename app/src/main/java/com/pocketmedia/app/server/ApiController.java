package com.pocketmedia.app.server;

import android.content.Context;
import android.net.Uri;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.pocketmedia.app.access.AccessControlManager;
import com.pocketmedia.app.access.AccessPolicy;
import com.pocketmedia.app.access.PermissionManager;
import com.pocketmedia.app.access.RoleManager;
import com.pocketmedia.app.analytics.BandwidthMonitor;
import com.pocketmedia.app.audit.AuditLogger;
import com.pocketmedia.app.database.AccessLogEntity;
import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.DeviceEntity;
import com.pocketmedia.app.database.FavoriteEntity;
import com.pocketmedia.app.database.FolderEntity;
import com.pocketmedia.app.database.MediaEntity;
import com.pocketmedia.app.database.PlaybackHistoryEntity;
import com.pocketmedia.app.database.SettingsEntity;
import com.pocketmedia.app.database.UserEntity;
import com.pocketmedia.app.media.MediaRepository;
import com.pocketmedia.app.media.ThumbnailManager;
import com.pocketmedia.app.security.AuthManager;
import com.pocketmedia.app.security.SessionManager;

import fi.iki.elonen.NanoHTTPD;
import fi.iki.elonen.NanoHTTPD.IHTTPSession;
import fi.iki.elonen.NanoHTTPD.Response;
import fi.iki.elonen.NanoHTTPD.Response.Status;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ApiController {

    private static final Gson gson = new Gson();

    public static Response handleApiRequest(Context context, IHTTPSession session, SessionManager.SessionInfo sessionInfo) {
        String uri = session.getUri();
        String method = session.getMethod().name();

        if (uri.equals("/api/status") && "GET".equalsIgnoreCase(method)) {
            return handleStatus(context);
        }

        if (uri.equals("/api/settings") && "GET".equalsIgnoreCase(method)) {
            return handleGetSettings(context);
        }

        if ((uri.equals("/api/auth/login") || uri.equals("/api/login")) && "POST".equalsIgnoreCase(method)) {
            return handleLogin(context, session);
        }

        // Require authentication for all subsequent APIs
        if (sessionInfo == null || sessionInfo.user == null) {
            JsonObject err = createResponseJson(false, "Unauthorized", null);
            return NanoHTTPD.newFixedLengthResponse(Status.UNAUTHORIZED, "application/json", gson.toJson(err));
        }

        if ("BLOCKED".equalsIgnoreCase(sessionInfo.user.status)) {
            JsonObject err = createResponseJson(false, "User account is blocked", null);
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "application/json", gson.toJson(err));
        }

        switch (uri) {
            case "/api/user/info":
                return handleUserInfo(context, sessionInfo);
            case "/api/media":
            case "/api/media/photos":
            case "/api/media/videos":
                return handleGetMedia(context, session, sessionInfo);
            case "/api/search":
                return handleSearchMedia(context, session, sessionInfo);
            case "/api/folders":
                return handleGetFolders(context, sessionInfo);
            case "/api/thumbnail":
                return handleGetThumbnail(context, session, sessionInfo);
            case "/api/stats":
                return handleGetStats(context, sessionInfo);
            case "/api/favorites/toggle":
                return handleToggleFavorite(context, session, sessionInfo);
            case "/api/favorites":
                return handleGetFavorites(context, sessionInfo);
            case "/api/albums":
                return handleGetAlbums(context, sessionInfo);
            case "/api/admin/albums/create":
                return handleCreateAlbum(context, session, sessionInfo);
            case "/api/admin/website/versions":
                return handleGetWebsiteVersions(context, sessionInfo);
            case "/api/admin/website/rollback":
                return handleRollbackWebsiteConfig(context, session, sessionInfo);
            case "/api/hosted-websites":
                return handleGetHostedWebsites(context, sessionInfo);
            case "/api/admin/hosted-websites/import":
                return handleImportHostedWebsite(context, session, sessionInfo);
            case "/api/admin/hosted-websites/update":
                return handleUpdateHostedWebsite(context, session, sessionInfo);
            case "/api/admin/hosted-websites/delete":
                return handleDeleteHostedWebsite(context, session, sessionInfo);
            case "/api/duplicates":
                return handleGetDuplicates(context, sessionInfo);
            case "/api/history/update":
                return handleUpdateHistory(context, session, sessionInfo);
            case "/api/history/recent":
                return handleGetRecentHistory(context, sessionInfo);
            case "/api/history/clear":
                return handleClearHistory(context, sessionInfo);
            case "/api/admin/settings":
                return handleUpdateSettings(context, session, sessionInfo);
            case "/api/admin/devices":
                return handleGetAdminDevices(context, sessionInfo);
            case "/api/admin/devices/block":
                return handleBlockDevice(context, session, sessionInfo);
            case "/api/admin/devices/unblock":
                return handleUnblockDevice(context, session, sessionInfo);
            case "/api/admin/sessions/revoke":
                return handleRevokeSession(context, session, sessionInfo);
            case "/api/admin/audit-logs":
                return handleGetAuditLogs(context, sessionInfo);
            case "/api/admin/audit-logs/clear":
                return handleClearAuditLogs(context, sessionInfo);
            case "/api/admin/activity-logs":
                return handleGetActivityLogs(context, sessionInfo);
            case "/api/admin/activity-logs/clear":
                return handleClearActivityLogs(context, sessionInfo);
            case "/api/admin/backup":
            case "/api/admin/backup/create":
                return handleCreateBackup(context, sessionInfo);
            case "/api/admin/diagnostics":
                return handleGetDiagnostics(context, sessionInfo);
            case "/api/admin/repair-index":
                return handleRepairIndex(context, sessionInfo);
            case "/api/auth/logout":
            case "/api/logout":
                return handleLogout(context, sessionInfo);
            default:
                JsonObject err = createResponseJson(false, "Endpoint not found", null);
                return NanoHTTPD.newFixedLengthResponse(Status.NOT_FOUND, "application/json", gson.toJson(err));
        }
    }

    private static JsonObject createResponseJson(boolean success, String message, JsonObject data) {
        JsonObject json = new JsonObject();
        json.addProperty("success", success);
        if (message != null) json.addProperty("message", message);
        if (data != null) json.add("data", data);
        return json;
    }

    private static Response handleStatus(Context context) {
        JsonObject data = new JsonObject();
        data.addProperty("serverRunning", ServerManager.getInstance(context).getIsRunning().getValue() != null && ServerManager.getInstance(context).getIsRunning().getValue());
        data.addProperty("hasPassword", AuthManager.hasOwnerPassword(context));
        data.addProperty("uptimeMs", ServerManager.getInstance(context).getUptimeMs());

        JsonObject res = createResponseJson(true, "Server status retrieved", data);
        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(res));
    }

    private static Response handleGetSettings(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        com.pocketmedia.app.database.WebsiteConfigEntity pubConfig = db.websiteConfigDao().getPublishedConfigSync();
        SettingsEntity settings = db.settingsDao().getSettingsSync();

        JsonObject data = new JsonObject();
        if (pubConfig != null) {
            data.addProperty("websiteTitle", pubConfig.websiteTitle);
            data.addProperty("welcomeMessage", pubConfig.welcomeMessage != null ? pubConfig.welcomeMessage : "Welcome to PocketMedia Personal Cloud");
            data.addProperty("announcementBanner", pubConfig.announcementBanner != null ? pubConfig.announcementBanner : "");
            data.addProperty("accentColor", pubConfig.accentColor != null ? pubConfig.accentColor : "#6366f1");
            data.addProperty("themePreset", pubConfig.themePreset != null ? pubConfig.themePreset : "Modern Dark");
            data.addProperty("galleryLayout", pubConfig.galleryLayout != null ? pubConfig.galleryLayout : "grid");
            data.addProperty("footerText", pubConfig.footerText != null ? pubConfig.footerText : "Powered by PocketMedia Cloud V2");
        } else if (settings != null) {
            data.addProperty("websiteTitle", settings.websiteTitle);
            data.addProperty("welcomeMessage", settings.welcomeMessage);
            data.addProperty("accentColor", settings.accentColor);
            data.addProperty("defaultSort", settings.defaultSort);
            data.addProperty("galleryLayout", settings.galleryLayout);
        } else {
            data.addProperty("websiteTitle", "PocketMedia Cloud");
            data.addProperty("welcomeMessage", "Welcome to PocketMedia Personal Cloud");
            data.addProperty("accentColor", "#6366f1");
            data.addProperty("galleryLayout", "grid");
        }

        JsonObject res = createResponseJson(true, "Settings retrieved", data);
        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(res));
    }

    private static Response handleUpdateSettings(Context context, IHTTPSession session, SessionManager.SessionInfo sessionInfo) {
        if (!PermissionManager.hasPermission(context, sessionInfo.user, AccessPolicy.SERVER_CONFIG)) {
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "application/json", gson.toJson(createResponseJson(false, "Server config permission required", null)));
        }

        try {
            Map<String, String> files = new HashMap<>();
            session.parseBody(files);
            Map<String, String> params = session.getParms();
            String postData = files.get("postData");

            String title = params.get("websiteTitle");
            String welcome = params.get("welcomeMessage");
            String accent = params.get("accentColor");
            String sort = params.get("defaultSort");
            String layout = params.get("galleryLayout");

            if (postData != null && !postData.isEmpty()) {
                JsonObject json = gson.fromJson(postData, JsonObject.class);
                if (json != null) {
                    if (json.has("websiteTitle")) title = json.get("websiteTitle").getAsString();
                    if (json.has("welcomeMessage")) welcome = json.get("welcomeMessage").getAsString();
                    if (json.has("accentColor")) accent = json.get("accentColor").getAsString();
                    if (json.has("defaultSort")) sort = json.get("defaultSort").getAsString();
                    if (json.has("galleryLayout")) layout = json.get("galleryLayout").getAsString();
                }
            }

            AppDatabase db = AppDatabase.getInstance(context);
            SettingsEntity settings = db.settingsDao().getSettingsSync();
            if (settings == null) {
                settings = new SettingsEntity(title, welcome, accent, sort, layout, false, 100L * 1024 * 1024, System.currentTimeMillis());
            } else {
                if (title != null) settings.websiteTitle = title;
                if (welcome != null) settings.welcomeMessage = welcome;
                if (accent != null) settings.accentColor = accent;
                if (sort != null) settings.defaultSort = sort;
                if (layout != null) settings.galleryLayout = layout;
                settings.updatedAt = System.currentTimeMillis();
            }

            db.settingsDao().insertOrUpdate(settings);
            return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Website settings updated", null)));
        } catch (Exception e) {
            return NanoHTTPD.newFixedLengthResponse(Status.INTERNAL_ERROR, "application/json", gson.toJson(createResponseJson(false, "Update failed: " + e.getMessage(), null)));
        }
    }

    private static Response handleLogin(Context context, IHTTPSession session) {
        try {
            Map<String, String> files = new HashMap<>();
            session.parseBody(files);
            Map<String, String> params = session.getParms();
            String postData = files.get("postData");

            String password = params.get("password");
            String deviceLabel = params.get("deviceLabel");
            String fingerprint = params.get("fingerprint");
            String deviceType = params.get("deviceType");
            String clientIp = session.getRemoteIpAddress();

            if (postData != null && !postData.isEmpty()) {
                try {
                    JsonObject json = gson.fromJson(postData, JsonObject.class);
                    if (json != null) {
                        if (json.has("password")) password = json.get("password").getAsString();
                        if (json.has("deviceLabel")) deviceLabel = json.get("deviceLabel").getAsString();
                        if (json.has("fingerprint")) fingerprint = json.get("fingerprint").getAsString();
                        if (json.has("deviceType")) deviceType = json.get("deviceType").getAsString();
                    }
                } catch (Exception ignored) {}
            }

            String token = AuthManager.loginWithPassword(context, password, deviceLabel, fingerprint, clientIp, deviceType);

            if (token != null) {
                AuditLogger.log(context, 0, 0, clientIp, "LOGIN", "Device: " + deviceLabel, "SUCCESS");
                JsonObject data = new JsonObject();
                data.addProperty("token", token);
                JsonObject res = createResponseJson(true, "Login successful", data);
                return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(res));
            } else {
                AuditLogger.log(context, 0, 0, clientIp, "LOGIN", "Device: " + deviceLabel, "DENIED");
                JsonObject err = createResponseJson(false, "Invalid administrator password", null);
                return NanoHTTPD.newFixedLengthResponse(Status.UNAUTHORIZED, "application/json", gson.toJson(err));
            }
        } catch (Exception e) {
            JsonObject err = createResponseJson(false, "Login failed: " + e.getMessage(), null);
            return NanoHTTPD.newFixedLengthResponse(Status.INTERNAL_ERROR, "application/json", gson.toJson(err));
        }
    }

    private static Response handleUserInfo(Context context, SessionManager.SessionInfo sessionInfo) {
        JsonObject data = new JsonObject();
        data.addProperty("userId", sessionInfo.user.id);
        data.addProperty("displayName", sessionInfo.user.displayName);
        data.addProperty("role", sessionInfo.user.role);
        data.addProperty("status", sessionInfo.user.status);
        data.addProperty("deviceLabel", sessionInfo.device.deviceLabel);

        List<String> userPerms = new ArrayList<>();
        for (String perm : AccessPolicy.ALL_PERMISSIONS) {
            if (PermissionManager.hasPermission(context, sessionInfo.user, perm)) {
                userPerms.add(perm);
            }
        }
        data.add("permissions", gson.toJsonTree(userPerms));

        JsonObject res = createResponseJson(true, "User info retrieved", data);
        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(res));
    }

    private static Response handleGetMedia(Context context, IHTTPSession session, SessionManager.SessionInfo sessionInfo) {
        String uri = session.getUri();
        Map<String, String> params = session.getParms();

        String type = params.get("type"); // "IMAGE", "VIDEO", or empty
        if (uri.endsWith("/photos")) type = "IMAGE";
        if (uri.endsWith("/videos")) type = "VIDEO";

        String query = params.get("query");
        String folderIdStr = params.get("folderId");
        int limit = 200;
        int offset = 0;

        try {
            if (params.containsKey("limit")) limit = Integer.parseInt(params.get("limit"));
            if (params.containsKey("offset")) offset = Integer.parseInt(params.get("offset"));
        } catch (Exception ignored) {}

        AppDatabase db = AppDatabase.getInstance(context);
        List<Long> allowedFolderIds = AccessControlManager.getAllowedFolderIds(context, sessionInfo.user);

        List<MediaEntity> mediaList;
        if (query != null && !query.trim().isEmpty()) {
            mediaList = db.mediaDao().searchMediaSync(query.trim(), limit, offset);
        } else if (folderIdStr != null && !folderIdStr.trim().isEmpty()) {
            long folderId = Long.parseLong(folderIdStr.trim());
            mediaList = db.mediaDao().getMediaByFolderSync(folderId, limit, offset);
        } else if ("IMAGE".equalsIgnoreCase(type) || "VIDEO".equalsIgnoreCase(type)) {
            if (RoleManager.ROLE_ADMIN.equalsIgnoreCase(sessionInfo.user.role)) {
                mediaList = db.mediaDao().getMediaByTypeSync(type.toUpperCase(), limit, offset);
            } else {
                mediaList = db.mediaDao().getMediaByTypeAndFoldersSync(type.toUpperCase(), allowedFolderIds, limit, offset);
            }
        } else {
            mediaList = db.mediaDao().getMediaByTypeSync("IMAGE", limit, offset);
            mediaList.addAll(db.mediaDao().getMediaByTypeSync("VIDEO", limit, offset));
        }

        List<JsonObject> items = new ArrayList<>();
        for (MediaEntity m : mediaList) {
            if (AccessControlManager.canAccessMedia(context, sessionInfo.user, m)) {
                JsonObject item = createMediaJsonObject(context, sessionInfo.user.id, db, m);
                items.add(item);
            }
        }

        JsonObject data = new JsonObject();
        data.add("items", gson.toJsonTree(items));
        data.addProperty("total", items.size());

        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Media retrieved", data)));
    }

    private static Response handleSearchMedia(Context context, IHTTPSession session, SessionManager.SessionInfo sessionInfo) {
        Map<String, String> params = session.getParms();
        String query = params.get("query");
        String category = params.get("category"); // "IMAGE" or "VIDEO"

        AppDatabase db = AppDatabase.getInstance(context);
        int limit = 200;
        int offset = 0;
        try {
            if (params.containsKey("limit")) limit = Integer.parseInt(params.get("limit"));
            if (params.containsKey("offset")) offset = Integer.parseInt(params.get("offset"));
        } catch (Exception ignored) {}

        List<MediaEntity> rawList = (query != null && !query.trim().isEmpty()) ?
                db.mediaDao().searchMediaSync(query.trim(), limit, offset) :
                db.mediaDao().getMediaByTypeSync(category != null ? category.toUpperCase() : "IMAGE", limit, offset);

        List<JsonObject> items = new ArrayList<>();
        for (MediaEntity m : rawList) {
            if (AccessControlManager.canAccessMedia(context, sessionInfo.user, m)) {
                if (category == null || category.equalsIgnoreCase(m.mediaType)) {
                    items.add(createMediaJsonObject(context, sessionInfo.user.id, db, m));
                }
            }
        }

        JsonObject data = new JsonObject();
        data.add("items", gson.toJsonTree(items));
        data.addProperty("total", items.size());
        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Search completed", data)));
    }

    private static JsonObject createMediaJsonObject(Context context, long userId, AppDatabase db, MediaEntity m) {
        JsonObject item = new JsonObject();
        item.addProperty("id", m.id);
        item.addProperty("folderId", m.folderId);
        item.addProperty("displayName", m.displayName);
        item.addProperty("mimeType", m.mimeType);
        item.addProperty("size", m.size);
        item.addProperty("modifiedAt", m.modifiedAt);
        item.addProperty("mediaType", m.mediaType);
        item.addProperty("durationMs", m.durationMs);
        item.addProperty("width", m.width);
        item.addProperty("height", m.height);

        boolean isFav = db.favoriteDao().isFavoriteSync(userId, m.id);
        item.addProperty("isFavorite", isFav);

        PlaybackHistoryEntity history = db.playbackHistoryDao().getHistorySync(userId, m.id);
        if (history != null) {
            item.addProperty("lastPositionMs", history.positionMs);
        }

        return item;
    }

    private static Response handleToggleFavorite(Context context, IHTTPSession session, SessionManager.SessionInfo sessionInfo) {
        Map<String, String> params = session.getParms();
        String idStr = params.get("mediaId");
        if (idStr == null) {
            return NanoHTTPD.newFixedLengthResponse(Status.BAD_REQUEST, "application/json", gson.toJson(createResponseJson(false, "Missing mediaId", null)));
        }

        long mediaId = Long.parseLong(idStr);
        AppDatabase db = AppDatabase.getInstance(context);
        
        MediaEntity m = db.mediaDao().getById(mediaId);
        if (m == null || !AccessControlManager.canAccessMedia(context, sessionInfo.user, m)) {
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "application/json", gson.toJson(createResponseJson(false, "Forbidden", null)));
        }

        boolean isFav = db.favoriteDao().isFavoriteSync(sessionInfo.user.id, mediaId);

        if (isFav) {
            db.favoriteDao().delete(sessionInfo.user.id, mediaId);
        } else {
            db.favoriteDao().insert(new FavoriteEntity(sessionInfo.user.id, mediaId, System.currentTimeMillis()));
        }

        JsonObject data = new JsonObject();
        data.addProperty("isFavorite", !isFav);
        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Favorite toggled", data)));
    }

    private static Response handleGetFavorites(Context context, SessionManager.SessionInfo sessionInfo) {
        AppDatabase db = AppDatabase.getInstance(context);
        List<Long> favoriteIds = db.favoriteDao().getFavoriteMediaIdsSync(sessionInfo.user.id);

        List<JsonObject> items = new ArrayList<>();
        for (Long id : favoriteIds) {
            MediaEntity m = db.mediaDao().getById(id);
            if (m != null && AccessControlManager.canAccessMedia(context, sessionInfo.user, m)) {
                items.add(createMediaJsonObject(context, sessionInfo.user.id, db, m));
            }
        }

        JsonObject data = new JsonObject();
        data.add("items", gson.toJsonTree(items));
        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Favorites retrieved", data)));
    }

    private static Response handleGetDuplicates(Context context, SessionManager.SessionInfo sessionInfo) {
        List<MediaRepository.DuplicateGroup> groups = MediaRepository.getDuplicateGroups(context);
        List<JsonObject> groupJsons = new ArrayList<>();
        AppDatabase db = AppDatabase.getInstance(context);

        for (MediaRepository.DuplicateGroup g : groups) {
            JsonObject gJson = new JsonObject();
            gJson.addProperty("key", g.key);
            gJson.addProperty("size", g.size);
            List<JsonObject> items = new ArrayList<>();
            for (MediaEntity m : g.items) {
                if (AccessControlManager.canAccessMedia(context, sessionInfo.user, m)) {
                    items.add(createMediaJsonObject(context, sessionInfo.user.id, db, m));
                }
            }
            if (items.size() > 1) {
                gJson.add("items", gson.toJsonTree(items));
                groupJsons.add(gJson);
            }
        }

        JsonObject data = new JsonObject();
        data.add("groups", gson.toJsonTree(groupJsons));
        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Duplicates retrieved", data)));
    }

    private static Response handleUpdateHistory(Context context, IHTTPSession session, SessionManager.SessionInfo sessionInfo) {
        Map<String, String> params = session.getParms();
        String idStr = params.get("mediaId");
        String posStr = params.get("positionMs");
        String durStr = params.get("durationMs");

        if (idStr == null || posStr == null) {
            return NanoHTTPD.newFixedLengthResponse(Status.BAD_REQUEST, "application/json", gson.toJson(createResponseJson(false, "Missing parameters", null)));
        }

        long mediaId = Long.parseLong(idStr);
        long pos = Long.parseLong(posStr);
        long dur = durStr != null ? Long.parseLong(durStr) : 0;

        AppDatabase db = AppDatabase.getInstance(context);
        
        MediaEntity m = db.mediaDao().getById(mediaId);
        if (m == null || !AccessControlManager.canAccessMedia(context, sessionInfo.user, m)) {
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "application/json", gson.toJson(createResponseJson(false, "Forbidden", null)));
        }

        PlaybackHistoryEntity history = new PlaybackHistoryEntity(sessionInfo.user.id, mediaId, pos, dur, System.currentTimeMillis());
        db.playbackHistoryDao().insertOrUpdate(history);

        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "History updated", null)));
    }

    private static Response handleGetRecentHistory(Context context, SessionManager.SessionInfo sessionInfo) {
        AppDatabase db = AppDatabase.getInstance(context);
        List<PlaybackHistoryEntity> histories = db.playbackHistoryDao().getRecentHistorySync(sessionInfo.user.id, 50);

        List<JsonObject> items = new ArrayList<>();
        for (PlaybackHistoryEntity h : histories) {
            MediaEntity m = db.mediaDao().getById(h.mediaId);
            if (m != null && AccessControlManager.canAccessMedia(context, sessionInfo.user, m)) {
                JsonObject json = createMediaJsonObject(context, sessionInfo.user.id, db, m);
                json.addProperty("lastPositionMs", h.positionMs);
                json.addProperty("lastWatchedAt", h.lastWatchedAt);
                items.add(json);
            }
        }

        JsonObject data = new JsonObject();
        data.add("items", gson.toJsonTree(items));
        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Recent history retrieved", data)));
    }

    private static Response handleClearHistory(Context context, SessionManager.SessionInfo sessionInfo) {
        AppDatabase db = AppDatabase.getInstance(context);
        db.playbackHistoryDao().clearHistoryForUser(sessionInfo.user.id);
        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Playback history cleared", null)));
    }

    private static Response handleGetFolders(Context context, SessionManager.SessionInfo sessionInfo) {
        AppDatabase db = AppDatabase.getInstance(context);
        List<FolderEntity> allFolders = db.folderDao().getEnabledFoldersSync();
        List<JsonObject> allowedFolders = new ArrayList<>();

        for (FolderEntity f : allFolders) {
            if (AccessControlManager.canAccessFolder(context, sessionInfo.user, f.id)) {
                JsonObject json = new JsonObject();
                json.addProperty("id", f.id);
                json.addProperty("displayName", f.displayName);
                json.addProperty("sourceType", f.sourceType);
                json.addProperty("fileCount", f.fileCount);
                json.addProperty("totalSizeBytes", f.totalSizeBytes);
                allowedFolders.add(json);
            }
        }

        JsonObject data = new JsonObject();
        data.add("folders", gson.toJsonTree(allowedFolders));
        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Folders retrieved", data)));
    }

    private static Response handleGetThumbnail(Context context, IHTTPSession session, SessionManager.SessionInfo sessionInfo) {
        Map<String, String> params = session.getParms();
        String mediaIdStr = params.get("id");
        if (mediaIdStr == null) {
            return NanoHTTPD.newFixedLengthResponse(Status.BAD_REQUEST, "text/plain", "Missing id");
        }

        long mediaId = Long.parseLong(mediaIdStr);
        AppDatabase db = AppDatabase.getInstance(context);
        MediaEntity media = db.mediaDao().getById(mediaId);
        if (media == null || !AccessControlManager.canAccessMedia(context, sessionInfo.user, media)) {
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "text/plain", "Forbidden");
        }

        Uri uri = Uri.parse(media.documentUri);
        String cacheKey = "thumb_" + media.id + "_" + media.modifiedAt;
        byte[] thumbBytes = ThumbnailManager.getThumbnailBytes(context, uri, media.mediaType, cacheKey);

        if (thumbBytes != null) {
            ByteArrayInputStream bais = new ByteArrayInputStream(thumbBytes);
            Response res = NanoHTTPD.newFixedLengthResponse(Status.OK, "image/jpeg", bais, thumbBytes.length);
            res.addHeader("Cache-Control", "max-age=86400, public");
            return res;
        } else {
            return NanoHTTPD.newFixedLengthResponse(Status.NOT_FOUND, "text/plain", "Thumbnail not available");
        }
    }

    private static Response handleGetAdminDevices(Context context, SessionManager.SessionInfo sessionInfo) {
        if (!PermissionManager.hasPermission(context, sessionInfo.user, AccessPolicy.MANAGE_DEVICES)) {
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "application/json", gson.toJson(createResponseJson(false, "Manage devices permission required", null)));
        }

        AppDatabase db = AppDatabase.getInstance(context);
        List<DeviceEntity> devices = db.deviceDao().getAllDevicesSync();
        List<JsonObject> deviceList = new ArrayList<>();

        for (DeviceEntity d : devices) {
            JsonObject json = new JsonObject();
            json.addProperty("id", d.id);
            json.addProperty("deviceLabel", d.deviceLabel);
            json.addProperty("deviceType", d.deviceType);
            json.addProperty("lastIp", d.lastIp);
            json.addProperty("pairedAt", d.pairedAt);
            json.addProperty("lastActive", d.lastActive);
            deviceList.add(json);
        }

        JsonObject data = new JsonObject();
        data.add("devices", gson.toJsonTree(deviceList));
        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Devices retrieved", data)));
    }

    private static Response handleRevokeSession(Context context, IHTTPSession session, SessionManager.SessionInfo sessionInfo) {
        if (!PermissionManager.hasPermission(context, sessionInfo.user, AccessPolicy.MANAGE_DEVICES)) {
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "application/json", gson.toJson(createResponseJson(false, "Manage devices permission required", null)));
        }

        Map<String, String> params = session.getParms();
        String deviceIdStr = params.get("deviceId");
        if (deviceIdStr != null) {
            long deviceId = Long.parseLong(deviceIdStr);
            SessionManager.revokeAllForDevice(context, deviceId);
        }

        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Sessions revoked", null)));
    }

    private static Response handleBlockDevice(Context context, IHTTPSession session, SessionManager.SessionInfo sessionInfo) {
        if (!PermissionManager.hasPermission(context, sessionInfo.user, AccessPolicy.MANAGE_DEVICES)) {
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "application/json", gson.toJson(createResponseJson(false, "Manage devices permission required", null)));
        }

        Map<String, String> params = session.getParms();
        String deviceIdStr = params.get("deviceId");
        if (deviceIdStr != null) {
            long deviceId = Long.parseLong(deviceIdStr);
            AppDatabase db = AppDatabase.getInstance(context);
            DeviceEntity device = db.deviceDao().getById(deviceId);
            if (device != null) {
                AuthManager.blockUser(context, device.userId);
                SessionManager.revokeAllForDevice(context, deviceId);
                AuditLogger.log(context, sessionInfo.user.id, deviceId, session.getRemoteIpAddress(), "DEVICE_BLOCKED", "Blocked device: " + device.deviceLabel, "SUCCESS");
            }
        }
        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Device blocked", null)));
    }

    private static Response handleUnblockDevice(Context context, IHTTPSession session, SessionManager.SessionInfo sessionInfo) {
        if (!PermissionManager.hasPermission(context, sessionInfo.user, AccessPolicy.MANAGE_DEVICES)) {
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "application/json", gson.toJson(createResponseJson(false, "Manage devices permission required", null)));
        }

        Map<String, String> params = session.getParms();
        String deviceIdStr = params.get("deviceId");
        if (deviceIdStr != null) {
            long deviceId = Long.parseLong(deviceIdStr);
            AppDatabase db = AppDatabase.getInstance(context);
            DeviceEntity device = db.deviceDao().getById(deviceId);
            if (device != null) {
                AuthManager.unblockUser(context, device.userId);
                AuditLogger.log(context, sessionInfo.user.id, deviceId, session.getRemoteIpAddress(), "DEVICE_UNBLOCKED", "Unblocked device: " + device.deviceLabel, "SUCCESS");
            }
        }
        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Device unblocked", null)));
    }

    private static Response handleGetAuditLogs(Context context, SessionManager.SessionInfo sessionInfo) {
        if (!PermissionManager.hasPermission(context, sessionInfo.user, AccessPolicy.VIEW_LOGS)) {
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "application/json", gson.toJson(createResponseJson(false, "View logs permission required", null)));
        }

        AppDatabase db = AppDatabase.getInstance(context);
        List<AccessLogEntity> logs = db.accessLogDao().getRecentLogsSync(100);
        List<JsonObject> logJsons = new ArrayList<>();

        for (AccessLogEntity log : logs) {
            JsonObject json = new JsonObject();
            json.addProperty("id", log.id);
            json.addProperty("action", log.action);
            json.addProperty("details", log.details);
            json.addProperty("result", log.result);
            json.addProperty("clientIp", log.clientIp);
            json.addProperty("timestamp", log.timestamp);
            logJsons.add(json);
        }

        JsonObject data = new JsonObject();
        data.add("logs", gson.toJsonTree(logJsons));
        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Audit logs retrieved", data)));
    }

    private static Response handleClearAuditLogs(Context context, SessionManager.SessionInfo sessionInfo) {
        if (!PermissionManager.hasPermission(context, sessionInfo.user, AccessPolicy.VIEW_LOGS)) {
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "application/json", gson.toJson(createResponseJson(false, "View logs permission required", null)));
        }

        AppDatabase db = AppDatabase.getInstance(context);
        db.accessLogDao().clearAllLogs();
        AuditLogger.log(context, sessionInfo.user.id, sessionInfo.device.id, "127.0.0.1", "AUDIT_LOGS_CLEARED", "Cleared security audit log history", "SUCCESS");
        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Audit logs cleared", null)));
    }

    private static Response handleGetActivityLogs(Context context, SessionManager.SessionInfo sessionInfo) {
        if (!PermissionManager.hasPermission(context, sessionInfo.user, AccessPolicy.VIEW_LOGS)) {
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "application/json", gson.toJson(createResponseJson(false, "View logs permission required", null)));
        }

        AppDatabase db = AppDatabase.getInstance(context);
        List<com.pocketmedia.app.database.ActivityLogEntity> logs = db.activityLogDao().getRecentLogsSync(100);
        List<JsonObject> logJsons = new ArrayList<>();

        for (com.pocketmedia.app.database.ActivityLogEntity log : logs) {
            JsonObject json = new JsonObject();
            json.addProperty("id", log.id);
            json.addProperty("eventType", log.eventType);
            json.addProperty("description", log.description);
            json.addProperty("result", log.result);
            json.addProperty("clientIp", log.clientIp);
            json.addProperty("deviceLabel", log.deviceLabel);
            json.addProperty("resourceCategory", log.resourceCategory);
            json.addProperty("timestamp", log.timestamp);
            logJsons.add(json);
        }

        JsonObject data = new JsonObject();
        data.add("logs", gson.toJsonTree(logJsons));
        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Activity logs retrieved", data)));
    }

    private static Response handleClearActivityLogs(Context context, SessionManager.SessionInfo sessionInfo) {
        if (!PermissionManager.hasPermission(context, sessionInfo.user, AccessPolicy.VIEW_LOGS)) {
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "application/json", gson.toJson(createResponseJson(false, "View logs permission required", null)));
        }

        AppDatabase db = AppDatabase.getInstance(context);
        db.activityLogDao().clearAllLogs();
        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Activity logs cleared", null)));
    }

    private static Response handleCreateBackup(Context context, SessionManager.SessionInfo sessionInfo) {
        if (!PermissionManager.hasPermission(context, sessionInfo.user, AccessPolicy.MANAGE_BACKUPS)) {
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "application/json", gson.toJson(createResponseJson(false, "Manage backups permission required", null)));
        }

        try {
            String backupJsonStr = com.pocketmedia.app.media.BackupManager.createBackupPackageJson(context);
            JsonObject backupData = gson.fromJson(backupJsonStr, JsonObject.class);
            return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Backup generated successfully", backupData)));
        } catch (Exception e) {
            return NanoHTTPD.newFixedLengthResponse(Status.INTERNAL_ERROR, "application/json", gson.toJson(createResponseJson(false, "Backup failed: " + e.getMessage(), null)));
        }
    }

    private static Response handleGetDiagnostics(Context context, SessionManager.SessionInfo sessionInfo) {
        if (!PermissionManager.hasPermission(context, sessionInfo.user, AccessPolicy.VIEW_LOGS)) {
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "application/json", gson.toJson(createResponseJson(false, "View logs permission required", null)));
        }

        JsonObject health = com.pocketmedia.app.media.DiagnosticsManager.getSystemHealthReport(context);
        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Diagnostics retrieved", health)));
    }

    private static Response handleRepairIndex(Context context, SessionManager.SessionInfo sessionInfo) {
        if (!PermissionManager.hasPermission(context, sessionInfo.user, AccessPolicy.SERVER_CONFIG)) {
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "application/json", gson.toJson(createResponseJson(false, "Server config permission required", null)));
        }

        com.pocketmedia.app.media.RecoveryManager.repairMediaIndex(context, null);
        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Media index repair initiated", null)));
    }

    private static Response handleGetAlbums(Context context, SessionManager.SessionInfo sessionInfo) {
        AppDatabase db = AppDatabase.getInstance(context);
        List<com.pocketmedia.app.database.CustomAlbumEntity> albums = db.customAlbumDao().getAllAlbumsSync();
        List<JsonObject> albumJsons = new ArrayList<>();

        for (com.pocketmedia.app.database.CustomAlbumEntity album : albums) {
            JsonObject json = new JsonObject();
            json.addProperty("id", album.id);
            json.addProperty("name", album.name);
            json.addProperty("description", album.description);
            json.addProperty("createdAt", album.createdAt);
            albumJsons.add(json);
        }

        JsonObject data = new JsonObject();
        data.add("albums", gson.toJsonTree(albumJsons));
        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Albums retrieved", data)));
    }

    private static Response handleCreateAlbum(Context context, IHTTPSession session, SessionManager.SessionInfo sessionInfo) {
        if (!PermissionManager.hasPermission(context, sessionInfo.user, AccessPolicy.SERVER_CONFIG)) {
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "application/json", gson.toJson(createResponseJson(false, "Server config permission required", null)));
        }

        Map<String, String> params = session.getParms();
        String name = params.get("name");
        String desc = params.get("description");
        if (name == null || name.trim().isEmpty()) {
            return NanoHTTPD.newFixedLengthResponse(Status.BAD_REQUEST, "application/json", gson.toJson(createResponseJson(false, "Missing album name", null)));
        }

        AppDatabase db = AppDatabase.getInstance(context);
        long now = System.currentTimeMillis();
        com.pocketmedia.app.database.CustomAlbumEntity album = new com.pocketmedia.app.database.CustomAlbumEntity(name.trim(), desc != null ? desc.trim() : "", 0, now, now);
        long albumId = db.customAlbumDao().insertAlbum(album);

        JsonObject data = new JsonObject();
        data.addProperty("albumId", albumId);
        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Album created", data)));
    }

    private static Response handleGetWebsiteVersions(Context context, SessionManager.SessionInfo sessionInfo) {
        if (!PermissionManager.hasPermission(context, sessionInfo.user, AccessPolicy.SERVER_CONFIG)) {
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "application/json", gson.toJson(createResponseJson(false, "Server config permission required", null)));
        }

        AppDatabase db = AppDatabase.getInstance(context);
        List<com.pocketmedia.app.database.WebsiteConfigEntity> versions = db.websiteConfigDao().getAllVersionsSync(10);
        List<JsonObject> versionJsons = new ArrayList<>();

        for (com.pocketmedia.app.database.WebsiteConfigEntity v : versions) {
            JsonObject json = new JsonObject();
            json.addProperty("id", v.id);
            json.addProperty("version", v.version);
            json.addProperty("title", v.websiteTitle);
            json.addProperty("theme", v.themePreset);
            json.addProperty("isPublished", v.isPublished);
            json.addProperty("updatedAt", v.updatedAt);
            versionJsons.add(json);
        }

        JsonObject data = new JsonObject();
        data.add("versions", gson.toJsonTree(versionJsons));
        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Versions retrieved", data)));
    }

    private static Response handleRollbackWebsiteConfig(Context context, IHTTPSession session, SessionManager.SessionInfo sessionInfo) {
        if (!PermissionManager.hasPermission(context, sessionInfo.user, AccessPolicy.SERVER_CONFIG)) {
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "application/json", gson.toJson(createResponseJson(false, "Server config permission required", null)));
        }

        AppDatabase db = AppDatabase.getInstance(context);
        List<com.pocketmedia.app.database.WebsiteConfigEntity> versions = db.websiteConfigDao().getAllVersionsSync(5);
        if (versions != null && versions.size() > 1) {
            com.pocketmedia.app.database.WebsiteConfigEntity previous = versions.get(1);
            previous.isPublished = true;
            previous.updatedAt = System.currentTimeMillis();
            db.websiteConfigDao().insertOrUpdate(previous);
            return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Website rolled back to version " + previous.version, null)));
        }

        return NanoHTTPD.newFixedLengthResponse(Status.BAD_REQUEST, "application/json", gson.toJson(createResponseJson(false, "No previous version available", null)));
    }

    private static Response handleGetStats(Context context, SessionManager.SessionInfo sessionInfo) {
        AppDatabase db = AppDatabase.getInstance(context);
        JsonObject data = new JsonObject();
        data.addProperty("totalPhotos", db.mediaDao().getImageCountSync());
        data.addProperty("totalVideos", db.mediaDao().getVideoCountSync());
        data.addProperty("totalBytesTransferred", BandwidthMonitor.getTotalBytesTransferred());
        data.addProperty("currentSpeedBytesPerSec", BandwidthMonitor.getCurrentSpeedBytesPerSec());

        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Stats retrieved", data)));
    }

    private static Response handleGetHostedWebsites(Context context, SessionManager.SessionInfo sessionInfo) {
        AppDatabase db = AppDatabase.getInstance(context);
        List<com.pocketmedia.app.database.WebsiteEntity> sites = db.websiteDao().getAllWebsitesSync();
        JsonObject data = new JsonObject();
        data.add("websites", gson.toJsonTree(sites != null ? sites : Collections.emptyList()));
        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Hosted websites retrieved", data)));
    }

    private static Response handleImportHostedWebsite(Context context, IHTTPSession session, SessionManager.SessionInfo sessionInfo) {
        if (!PermissionManager.hasPermission(context, sessionInfo.user, AccessPolicy.SERVER_CONFIG)) {
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "application/json", gson.toJson(createResponseJson(false, "Server config permission required", null)));
        }
        try {
            Map<String, String> body = new HashMap<>();
            session.parseBody(body);
            String postData = body.get("postData");
            JsonObject json = gson.fromJson(postData, JsonObject.class);

            String name = json != null && json.has("name") ? json.get("name").getAsString().trim() : "New Website";
            String slug = json != null && json.has("slug") ? json.get("slug").getAsString().trim().toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_-]", "-") : "site-" + System.currentTimeMillis();
            String description = json != null && json.has("description") ? json.get("description").getAsString() : "";
            String rootTreeUri = json != null && json.has("rootTreeUri") ? json.get("rootTreeUri").getAsString() : null;
            String managedPath = json != null && json.has("managedPath") ? json.get("managedPath").getAsString() : null;
            String indexFile = json != null && json.has("indexFile") ? json.get("indexFile").getAsString().trim() : "index.html";
            boolean isPublic = json != null && json.has("isPublic") && json.get("isPublic").getAsBoolean();
            boolean spaFallback = json != null && json.has("spaFallback") && json.get("spaFallback").getAsBoolean();

            if (slug.isEmpty()) slug = "site-" + System.currentTimeMillis();

            long now = System.currentTimeMillis();
            com.pocketmedia.app.database.WebsiteEntity website = new com.pocketmedia.app.database.WebsiteEntity(
                    name, slug, description, rootTreeUri, managedPath, indexFile, true, isPublic, spaFallback, now, now, now
            );

            AppDatabase db = AppDatabase.getInstance(context);
            long id = db.websiteDao().insert(website);
            website.id = id;

            JsonObject data = new JsonObject();
            data.add("website", gson.toJsonTree(website));
            return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Website imported successfully", data)));
        } catch (Exception e) {
            return NanoHTTPD.newFixedLengthResponse(Status.BAD_REQUEST, "application/json", gson.toJson(createResponseJson(false, "Failed to import website: " + e.getMessage(), null)));
        }
    }

    private static Response handleUpdateHostedWebsite(Context context, IHTTPSession session, SessionManager.SessionInfo sessionInfo) {
        if (!PermissionManager.hasPermission(context, sessionInfo.user, AccessPolicy.SERVER_CONFIG)) {
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "application/json", gson.toJson(createResponseJson(false, "Server config permission required", null)));
        }
        try {
            Map<String, String> body = new HashMap<>();
            session.parseBody(body);
            String postData = body.get("postData");
            JsonObject json = gson.fromJson(postData, JsonObject.class);

            long id = json != null && json.has("id") ? json.get("id").getAsLong() : 0;
            AppDatabase db = AppDatabase.getInstance(context);
            com.pocketmedia.app.database.WebsiteEntity site = db.websiteDao().getByIdSync(id);
            if (site == null) {
                return NanoHTTPD.newFixedLengthResponse(Status.NOT_FOUND, "application/json", gson.toJson(createResponseJson(false, "Website not found", null)));
            }

            if (json.has("name")) site.name = json.get("name").getAsString();
            if (json.has("description")) site.description = json.get("description").getAsString();
            if (json.has("indexFile")) site.indexFile = json.get("indexFile").getAsString();
            if (json.has("isEnabled")) site.isEnabled = json.get("isEnabled").getAsBoolean();
            if (json.has("isPublic")) site.isPublic = json.get("isPublic").getAsBoolean();
            if (json.has("spaFallback")) site.spaFallback = json.get("spaFallback").getAsBoolean();
            site.updatedAt = System.currentTimeMillis();

            db.websiteDao().update(site);
            return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Website updated", null)));
        } catch (Exception e) {
            return NanoHTTPD.newFixedLengthResponse(Status.BAD_REQUEST, "application/json", gson.toJson(createResponseJson(false, "Failed to update website: " + e.getMessage(), null)));
        }
    }

    private static Response handleDeleteHostedWebsite(Context context, IHTTPSession session, SessionManager.SessionInfo sessionInfo) {
        if (!PermissionManager.hasPermission(context, sessionInfo.user, AccessPolicy.SERVER_CONFIG)) {
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "application/json", gson.toJson(createResponseJson(false, "Server config permission required", null)));
        }
        try {
            Map<String, String> body = new HashMap<>();
            session.parseBody(body);
            String postData = body.get("postData");
            JsonObject json = gson.fromJson(postData, JsonObject.class);

            long id = json != null && json.has("id") ? json.get("id").getAsLong() : 0;
            AppDatabase db = AppDatabase.getInstance(context);
            db.websiteDao().deleteById(id);
            return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Website registration removed", null)));
        } catch (Exception e) {
            return NanoHTTPD.newFixedLengthResponse(Status.BAD_REQUEST, "application/json", gson.toJson(createResponseJson(false, "Failed to delete website: " + e.getMessage(), null)));
        }
    }

    private static Response handleLogout(Context context, SessionManager.SessionInfo sessionInfo) {
        if (sessionInfo.session != null) {
            SessionManager.revokeSession(context, sessionInfo.session.id);
        }
        return NanoHTTPD.newFixedLengthResponse(Status.OK, "application/json", gson.toJson(createResponseJson(true, "Logged out", null)));
    }
}
