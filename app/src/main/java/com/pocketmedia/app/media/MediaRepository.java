package com.pocketmedia.app.media;

import android.content.Context;
import android.net.Uri;

import androidx.documentfile.provider.DocumentFile;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.FolderDao;
import com.pocketmedia.app.database.FolderEntity;
import com.pocketmedia.app.database.MediaDao;
import com.pocketmedia.app.database.MediaEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MediaRepository {

    public interface OnScanCompleteListener {
        void onComplete(int indexedCount);
    }

    public static class DuplicateGroup {
        public String key;
        public long size;
        public List<MediaEntity> items;

        public DuplicateGroup(String key, long size, List<MediaEntity> items) {
            this.key = key;
            this.size = size;
            this.items = items;
        }
    }

    public static void scanAllFolders(Context context, OnScanCompleteListener listener) {
        AppDatabase db = AppDatabase.getInstance(context);
        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<FolderEntity> folders = db.folderDao().getEnabledFoldersSync();
            int totalIndexed = 0;
            for (FolderEntity folder : folders) {
                totalIndexed += performFolderScan(context, folder);
            }
            if (listener != null) {
                listener.onComplete(totalIndexed);
            }
        });
    }

    public static void scanFolder(Context context, FolderEntity folder, OnScanCompleteListener listener) {
        AppDatabase db = AppDatabase.getInstance(context);
        AppDatabase.databaseWriteExecutor.execute(() -> {
            int count = performFolderScan(context, folder);
            if (listener != null) {
                listener.onComplete(count);
            }
        });
    }

    public static int scanFolderSync(Context context, FolderEntity folder) {
        return performFolderScan(context, folder);
    }

    private static int performFolderScan(Context context, FolderEntity folder) {
        AppDatabase db = AppDatabase.getInstance(context);
        MediaDao mediaDao = db.mediaDao();
        FolderDao folderDao = db.folderDao();

        Uri treeUri = Uri.parse(folder.treeUri);
        DocumentFile rootDoc = DocumentFile.fromTreeUri(context, treeUri);
        if (rootDoc == null || !rootDoc.exists() || !rootDoc.canRead()) {
            return 0;
        }

        // 1. Traverse directory and collect scanned media first WITHOUT deleting existing records
        List<MediaEntity> scannedMedia = new ArrayList<>();
        try {
            traverseDocumentTree(context, rootDoc, "", folder.id, scannedMedia);
        } catch (Exception e) {
            e.printStackTrace();
            return 0; // On failure, preserve existing valid records
        }

        // 2. Commit transactionally: delete previous and insert new records atomically
        final List<MediaEntity> finalScannedMedia = scannedMedia;
        db.runInTransaction(() -> {
            mediaDao.deleteByFolderId(folder.id);
            if (!finalScannedMedia.isEmpty()) {
                mediaDao.insertAll(finalScannedMedia);
            }

            long totalSize = 0;
            for (MediaEntity m : finalScannedMedia) {
                totalSize += m.size;
            }

            folder.fileCount = finalScannedMedia.size();
            folder.totalSizeBytes = totalSize;
            folder.lastScannedAt = System.currentTimeMillis();
            folderDao.update(folder);
        });

        return scannedMedia.size();
    }

    private static void traverseDocumentTree(Context context, DocumentFile directory, String currentRelativePath, long folderId, List<MediaEntity> scannedMedia) {
        DocumentFile[] files = directory.listFiles();
        if (files == null) return;

        for (DocumentFile file : files) {
            if (file.isDirectory()) {
                String subPath = currentRelativePath.isEmpty() ? file.getName() : currentRelativePath + "/" + file.getName();
                traverseDocumentTree(context, file, subPath, folderId, scannedMedia);
            } else if (file.isFile()) {
                String mimeType = file.getType();
                String name = file.getName();

                String fileExtMime = name != null ? getMimeTypeFromFileName(name) : null;
                if (fileExtMime != null) {
                    mimeType = fileExtMime;
                } else if (mimeType == null && name != null) {
                    mimeType = getMimeTypeFromFileName(name);
                }

                if (mimeType != null) {
                    String mediaType = null;
                    if (mimeType.startsWith("image/")) {
                        mediaType = "IMAGE";
                    } else if (mimeType.startsWith("video/")) {
                        mediaType = "VIDEO";
                    } else if (mimeType.startsWith("audio/")) {
                        mediaType = "AUDIO";
                    }

                    if (mediaType != null) {
                        long durationMs = 0;
                        int width = 0;
                        int height = 0;

                        if ("VIDEO".equals(mediaType)) {
                            MediaMetadataManager.MediaDetails details = MediaMetadataManager.extractVideoMetadata(context, file.getUri());
                            durationMs = details.durationMs;
                            width = details.width;
                            height = details.height;
                        } else if ("AUDIO".equals(mediaType)) {
                            MediaMetadataManager.MediaDetails details = MediaMetadataManager.extractAudioMetadata(context, file.getUri());
                            durationMs = details.durationMs;
                        } else if ("IMAGE".equals(mediaType)) {
                            MediaMetadataManager.MediaDetails details = MediaMetadataManager.extractImageMetadata(context, file.getUri());
                            width = details.width;
                            height = details.height;
                        }

                        MediaEntity entity = new MediaEntity(
                                folderId,
                                name != null ? name : "Unknown Media",
                                file.getUri().toString(),
                                currentRelativePath,
                                mimeType,
                                file.length(),
                                file.lastModified(),
                                mediaType,
                                durationMs,
                                width,
                                height
                        );
                        scannedMedia.add(entity);
                    }
                }
            }
        }
    }

    public static List<DuplicateGroup> getDuplicateGroups(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        List<MediaEntity> allMedia = db.mediaDao().getAllMediaSync();
        Map<String, List<MediaEntity>> sizeMap = new HashMap<>();

        for (MediaEntity m : allMedia) {
            if (m.size <= 0) continue;
            String key = m.mediaType + "_" + m.size + (m.durationMs > 0 ? "_" + (m.durationMs / 1000) : "");
            if (!sizeMap.containsKey(key)) {
                sizeMap.put(key, new ArrayList<>());
            }
            sizeMap.get(key).add(m);
        }

        List<DuplicateGroup> result = new ArrayList<>();
        for (Map.Entry<String, List<MediaEntity>> entry : sizeMap.entrySet()) {
            if (entry.getValue().size() > 1) {
                result.add(new DuplicateGroup(entry.getKey(), entry.getValue().get(0).size, entry.getValue()));
            }
        }
        return result;
    }

    private static String getMimeTypeFromFileName(String fileName) {
        if (fileName == null) return null;
        String lower = fileName.toLowerCase();

        // Images
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".webp")) return "image/webp";
        if (lower.endsWith(".gif")) return "image/gif";
        if (lower.endsWith(".bmp")) return "image/bmp";
        if (lower.endsWith(".heic") || lower.endsWith(".heif")) return "image/heif";
        if (lower.endsWith(".svg")) return "image/svg+xml";
        if (lower.endsWith(".ico")) return "image/x-icon";
        if (lower.endsWith(".tiff") || lower.endsWith(".tif")) return "image/tiff";

        // Videos
        if (lower.endsWith(".mp4")) return "video/mp4";
        if (lower.endsWith(".mkv")) return "video/x-matroska";
        if (lower.endsWith(".mov")) return "video/quicktime";
        if (lower.endsWith(".webm")) return "video/webm";
        if (lower.endsWith(".avi")) return "video/x-msvideo";
        if (lower.endsWith(".flv")) return "video/x-flv";
        if (lower.endsWith(".wmv")) return "video/x-ms-wmv";
        if (lower.endsWith(".3gp") || lower.endsWith(".3g2")) return "video/3gpp";
        if (lower.endsWith(".m4v")) return "video/x-m4v";
        if (lower.endsWith(".ts") || lower.endsWith(".mts") || lower.endsWith(".m2ts")) return "video/mp2t";
        if (lower.endsWith(".ogv")) return "video/ogg";
        if (lower.endsWith(".mpg") || lower.endsWith(".mpeg")) return "video/mpeg";

        // Audio / MP3
        if (lower.endsWith(".mp3")) return "audio/mpeg";
        if (lower.endsWith(".m4a")) return "audio/mp4";
        if (lower.endsWith(".aac")) return "audio/aac";
        if (lower.endsWith(".flac")) return "audio/flac";
        if (lower.endsWith(".wav")) return "audio/x-wav";
        if (lower.endsWith(".ogg") || lower.endsWith(".opus")) return "audio/ogg";
        if (lower.endsWith(".amr")) return "audio/amr";
        if (lower.endsWith(".wma")) return "audio/x-ms-wma";

        return null;
    }
}
