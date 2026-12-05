package com.pocketmedia.app.media;

import android.content.Context;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.FolderEntity;
import com.pocketmedia.app.database.MediaEntity;
import com.pocketmedia.app.database.SettingsEntity;
import com.pocketmedia.app.database.WebsiteEntity;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

public class BackupManager {

    private static final Gson gson = new Gson();

    public static class RestoreReport {
        public boolean success;
        public String message;
        public int restoredFolders;
        public int restoredMedia;
        public int restoredWebsites;

        public RestoreReport(boolean success, String message, int restoredFolders, int restoredMedia, int restoredWebsites) {
            this.success = success;
            this.message = message;
            this.restoredFolders = restoredFolders;
            this.restoredMedia = restoredMedia;
            this.restoredWebsites = restoredWebsites;
        }
    }

    public static String createBackupPackageJson(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);

        JsonObject root = new JsonObject();
        JsonObject manifest = new JsonObject();
        manifest.addProperty("version", "4.0");
        manifest.addProperty("app", "PocketMedia");
        manifest.addProperty("timestamp", System.currentTimeMillis());
        root.add("manifest", manifest);

        // 1. Settings
        SettingsEntity settings = db.settingsDao().getSettingsSync();
        if (settings != null) {
            JsonObject sJson = new JsonObject();
            sJson.addProperty("websiteTitle", settings.websiteTitle);
            sJson.addProperty("welcomeMessage", settings.welcomeMessage);
            sJson.addProperty("accentColor", settings.accentColor);
            sJson.addProperty("defaultSort", settings.defaultSort);
            sJson.addProperty("galleryLayout", settings.galleryLayout);
            root.add("settings", sJson);
        }

        // 2. Folders
        List<FolderEntity> folders = db.folderDao().getEnabledFoldersSync();
        JsonArray foldersArr = new JsonArray();
        for (FolderEntity f : folders) {
            JsonObject fJson = new JsonObject();
            fJson.addProperty("displayName", f.displayName);
            fJson.addProperty("treeUri", f.treeUri);
            fJson.addProperty("sourceType", f.sourceType);
            fJson.addProperty("fileCount", f.fileCount);
            fJson.addProperty("totalSizeBytes", f.totalSizeBytes);
            foldersArr.add(fJson);
        }
        root.add("folders", foldersArr);

        // 3. Media Metadata Index
        List<MediaEntity> mediaList = db.mediaDao().getAllMediaSync();
        JsonArray mediaArr = new JsonArray();
        for (MediaEntity m : mediaList) {
            JsonObject mJson = new JsonObject();
            mJson.addProperty("displayName", m.displayName);
            mJson.addProperty("documentUri", m.documentUri);
            mJson.addProperty("relativePath", m.relativePath);
            mJson.addProperty("mimeType", m.mimeType);
            mJson.addProperty("size", m.size);
            mJson.addProperty("modifiedAt", m.modifiedAt);
            mJson.addProperty("mediaType", m.mediaType);
            mJson.addProperty("durationMs", m.durationMs);
            mJson.addProperty("width", m.width);
            mJson.addProperty("height", m.height);
            mediaArr.add(mJson);
        }
        root.add("media", mediaArr);

        // 4. Hosted Website Registrations
        List<WebsiteEntity> websites = db.websiteDao().getAllWebsitesSync();
        JsonArray sitesArr = new JsonArray();
        for (WebsiteEntity w : websites) {
            JsonObject wJson = new JsonObject();
            wJson.addProperty("name", w.name);
            wJson.addProperty("slug", w.slug);
            wJson.addProperty("description", w.description);
            wJson.addProperty("rootTreeUri", w.rootTreeUri);
            wJson.addProperty("managedPath", w.managedPath);
            wJson.addProperty("indexFile", w.indexFile);
            wJson.addProperty("isEnabled", w.isEnabled);
            wJson.addProperty("isPublic", w.isPublic);
            wJson.addProperty("spaFallback", w.spaFallback);
            sitesArr.add(wJson);
        }
        root.add("hostedWebsites", sitesArr);

        String rawJson = gson.toJson(root);
        String checksum = computeSha256(rawJson);

        JsonObject finalPackage = new JsonObject();
        finalPackage.addProperty("checksum", checksum);
        finalPackage.add("payload", root);

        return gson.toJson(finalPackage);
    }

    public static void exportBackupToStream(Context context, OutputStream os) throws Exception {
        String json = createBackupPackageJson(context);
        os.write(json.getBytes(StandardCharsets.UTF_8));
        os.flush();
    }

    public static RestoreReport restoreBackupFromStream(Context context, InputStream is) {
        try {
            long MAX_BACKUP_SIZE = 50 * 1024 * 1024; // 50 MB limits
            StringBuilder sb = new StringBuilder();
            byte[] buffer = new byte[8192];
            int bytesRead;
            long totalBytes = 0;
            
            while ((bytesRead = is.read(buffer)) != -1) {
                totalBytes += bytesRead;
                if (totalBytes > MAX_BACKUP_SIZE) {
                    return new RestoreReport(false, "Backup file exceeds maximum allowed size (50MB)", 0, 0, 0);
                }
                sb.append(new String(buffer, 0, bytesRead, StandardCharsets.UTF_8));
            }

            JsonObject packageJson;
            try {
                packageJson = gson.fromJson(sb.toString(), JsonObject.class);
            } catch (Exception e) {
                return new RestoreReport(false, "Invalid JSON structure or corrupted file", 0, 0, 0);
            }

            if (packageJson == null || !packageJson.has("payload") || !packageJson.has("checksum")) {
                return new RestoreReport(false, "Invalid backup package structure", 0, 0, 0);
            }

            JsonObject payload = packageJson.getAsJsonObject("payload");
            String checksum = packageJson.get("checksum").getAsString();
            String calculatedChecksum = computeSha256(gson.toJson(payload));

            if (checksum.isEmpty() || !checksum.equalsIgnoreCase(calculatedChecksum)) {
                return new RestoreReport(false, "Backup checksum integrity verification failed", 0, 0, 0);
            }

            if (!payload.has("manifest")) {
                return new RestoreReport(false, "Missing backup manifest", 0, 0, 0);
            }
            
            JsonObject manifest = payload.getAsJsonObject("manifest");
            if (manifest.has("app") && !manifest.get("app").getAsString().equals("PocketMedia")) {
                return new RestoreReport(false, "Backup belongs to a different application", 0, 0, 0);
            }
            
            if (!manifest.has("version")) {
                return new RestoreReport(false, "Missing backup version", 0, 0, 0);
            }
            
            float version = manifest.get("version").getAsFloat();
            float CURRENT_VERSION = 4.0f;
            if (version > CURRENT_VERSION) {
                return new RestoreReport(false, "Backup version (" + version + ") is newer than supported version (" + CURRENT_VERSION + ")", 0, 0, 0);
            }

            AppDatabase db = AppDatabase.getInstance(context);

            final int[] restoredCounts = new int[3]; // [folders, media, websites]
            final String[] errorRef = new String[1];

            db.runInTransaction(() -> {
                try {
                    // Restore Settings
                    if (payload.has("settings")) {
                        JsonObject sJson = payload.getAsJsonObject("settings");
                        SettingsEntity settings = db.settingsDao().getSettingsSync();
                        if (settings == null) {
                            settings = new SettingsEntity(
                                    sJson.has("websiteTitle") ? sJson.get("websiteTitle").getAsString() : "PocketMedia Cloud",
                                    sJson.has("welcomeMessage") ? sJson.get("welcomeMessage").getAsString() : "Welcome",
                                    sJson.has("accentColor") ? sJson.get("accentColor").getAsString() : "#6366f1",
                                    sJson.has("defaultSort") ? sJson.get("defaultSort").getAsString() : "date-desc",
                                    sJson.has("galleryLayout") ? sJson.get("galleryLayout").getAsString() : "grid",
                                    false,
                                    100L * 1024 * 1024,
                                    System.currentTimeMillis()
                            );
                        } else {
                            if (sJson.has("websiteTitle")) settings.websiteTitle = sJson.get("websiteTitle").getAsString();
                            if (sJson.has("welcomeMessage")) settings.welcomeMessage = sJson.get("welcomeMessage").getAsString();
                            if (sJson.has("accentColor")) settings.accentColor = sJson.get("accentColor").getAsString();
                            if (sJson.has("defaultSort")) settings.defaultSort = sJson.get("defaultSort").getAsString();
                            if (sJson.has("galleryLayout")) settings.galleryLayout = sJson.get("galleryLayout").getAsString();
                            settings.updatedAt = System.currentTimeMillis();
                        }
                        db.settingsDao().insertOrUpdate(settings);
                    }

                    // Restore Folders
                    if (payload.has("folders")) {
                        JsonArray foldersArr = payload.getAsJsonArray("folders");
                        long now = System.currentTimeMillis();
                        for (int i = 0; i < foldersArr.size(); i++) {
                            JsonObject fJson = foldersArr.get(i).getAsJsonObject();
                            String treeUri = fJson.get("treeUri").getAsString();
                            FolderEntity folder = db.folderDao().getByTreeUri(treeUri);
                            if (folder == null) {
                                folder = new FolderEntity(
                                        fJson.get("displayName").getAsString(),
                                        treeUri,
                                        fJson.has("sourceType") ? fJson.get("sourceType").getAsString() : "SAF_TREE",
                                        true,
                                        fJson.has("fileCount") ? fJson.get("fileCount").getAsInt() : 0,
                                        fJson.has("totalSizeBytes") ? fJson.get("totalSizeBytes").getAsLong() : 0,
                                        now,
                                        now
                                );
                                long folderId = db.folderDao().insert(folder);
                                folder.id = folderId;
                                restoredCounts[0]++;
                            }
                        }
                    }

                    // Restore Hosted Websites
                    if (payload.has("hostedWebsites")) {
                        JsonArray sitesArr = payload.getAsJsonArray("hostedWebsites");
                        long now = System.currentTimeMillis();
                        for (int i = 0; i < sitesArr.size(); i++) {
                            JsonObject wJson = sitesArr.get(i).getAsJsonObject();
                            String slug = wJson.get("slug").getAsString();
                            WebsiteEntity existing = db.websiteDao().getBySlugSync(slug);
                            if (existing == null) {
                                WebsiteEntity site = new WebsiteEntity(
                                        wJson.get("name").getAsString(),
                                        slug,
                                        wJson.has("description") ? wJson.get("description").getAsString() : "",
                                        wJson.has("rootTreeUri") && !wJson.get("rootTreeUri").isJsonNull() ? wJson.get("rootTreeUri").getAsString() : null,
                                        wJson.has("managedPath") && !wJson.get("managedPath").isJsonNull() ? wJson.get("managedPath").getAsString() : null,
                                        wJson.has("indexFile") ? wJson.get("indexFile").getAsString() : "index.html",
                                        wJson.has("isEnabled") && wJson.get("isEnabled").getAsBoolean(),
                                        wJson.has("isPublic") && wJson.get("isPublic").getAsBoolean(),
                                        wJson.has("spaFallback") && wJson.get("spaFallback").getAsBoolean(),
                                        now, now, now
                                );
                                db.websiteDao().insert(site);
                                restoredCounts[2]++;
                            }
                        }
                    }
                } catch (Exception e) {
                    errorRef[0] = e.getMessage();
                    throw new RuntimeException("Restore transaction failed", e);
                }
            });

            if (errorRef[0] != null) {
                return new RestoreReport(false, "Restore failed and rolled back: " + errorRef[0], 0, 0, 0);
            }

            // Rescan media for folders outside of transaction
            if (payload.has("folders")) {
                JsonArray foldersArr = payload.getAsJsonArray("folders");
                for (int i = 0; i < foldersArr.size(); i++) {
                    JsonObject fJson = foldersArr.get(i).getAsJsonObject();
                    String treeUri = fJson.get("treeUri").getAsString();
                    FolderEntity folder = db.folderDao().getByTreeUri(treeUri);
                    if (folder != null) {
                        try {
                            int mediaCount = MediaRepository.scanFolderSync(context, folder);
                            restoredCounts[1] += mediaCount;
                        } catch (Exception e) {
                            // Suppress scan exceptions to keep the restore successful
                        }
                    }
                }
            }

            return new RestoreReport(true, "Backup restored successfully", restoredCounts[0], restoredCounts[1], restoredCounts[2]);
        } catch (Exception e) {
            return new RestoreReport(false, "Restore failed: " + e.getMessage(), 0, 0, 0);
        }
    }

    private static String computeSha256(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
