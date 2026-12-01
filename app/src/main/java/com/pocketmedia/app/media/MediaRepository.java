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
import java.util.List;

public class MediaRepository {

    public interface OnScanCompleteListener {
        void onComplete(int indexedCount);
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

    private static int performFolderScan(Context context, FolderEntity folder) {
        AppDatabase db = AppDatabase.getInstance(context);
        MediaDao mediaDao = db.mediaDao();
        FolderDao folderDao = db.folderDao();

        Uri treeUri = Uri.parse(folder.treeUri);
        DocumentFile rootDoc = DocumentFile.fromTreeUri(context, treeUri);
        if (rootDoc == null || !rootDoc.exists() || !rootDoc.canRead()) {
            return 0;
        }

        // Delete existing media entries for this folder before rescan
        mediaDao.deleteByFolderId(folder.id);

        List<MediaEntity> scannedMedia = new ArrayList<>();
        traverseDocumentTree(context, rootDoc, "", folder.id, scannedMedia);

        mediaDao.insertAll(scannedMedia);

        long totalSize = 0;
        for (MediaEntity m : scannedMedia) {
            totalSize += m.size;
        }

        folder.fileCount = scannedMedia.size();
        folder.totalSizeBytes = totalSize;
        folder.lastScannedAt = System.currentTimeMillis();
        folderDao.update(folder);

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

                if (mimeType == null && name != null) {
                    mimeType = getMimeTypeFromFileName(name);
                }

                if (mimeType != null) {
                    String mediaType = null;
                    if (mimeType.startsWith("image/")) {
                        mediaType = "IMAGE";
                    } else if (mimeType.startsWith("video/")) {
                        mediaType = "VIDEO";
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

    private static String getMimeTypeFromFileName(String fileName) {
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".webp")) return "image/webp";
        if (lower.endsWith(".gif")) return "image/gif";
        if (lower.endsWith(".bmp")) return "image/bmp";
        if (lower.endsWith(".mp4")) return "video/mp4";
        if (lower.endsWith(".mkv")) return "video/x-matroska";
        if (lower.endsWith(".mov")) return "video/quicktime";
        if (lower.endsWith(".webm")) return "video/webm";
        if (lower.endsWith(".avi")) return "video/x-msvideo";
        return null;
    }
}
