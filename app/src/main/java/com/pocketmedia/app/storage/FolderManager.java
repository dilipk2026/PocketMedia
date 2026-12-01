package com.pocketmedia.app.storage;

import android.content.Context;
import android.net.Uri;

import androidx.documentfile.provider.DocumentFile;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.FolderDao;
import com.pocketmedia.app.database.FolderEntity;
import com.pocketmedia.app.media.MediaRepository;

public class FolderManager {

    public static void addSharedFolder(Context context, Uri treeUri, String sourceType, OnFolderOperationListener listener) {
        if (treeUri == null) {
            if (listener != null) listener.onError("Invalid Uri");
            return;
        }

        UriAccessManager.takePersistablePermission(context, treeUri);

        DocumentFile docFile = DocumentFile.fromTreeUri(context, treeUri);
        if (docFile == null || !docFile.exists()) {
            if (listener != null) listener.onError("Folder does not exist or is inaccessible");
            return;
        }

        String displayName = docFile.getName();
        if (displayName == null || displayName.isEmpty()) {
            displayName = "Shared Folder";
        }

        AppDatabase db = AppDatabase.getInstance(context);
        FolderDao folderDao = db.folderDao();

        String uriString = treeUri.toString();

        final String folderDisplayName = displayName;
        AppDatabase.databaseWriteExecutor.execute(() -> {
            FolderEntity existing = folderDao.getByTreeUri(uriString);
            if (existing != null) {
                if (listener != null) listener.onError("Folder already registered");
                return;
            }

            long now = System.currentTimeMillis();
            FolderEntity folder = new FolderEntity(
                    folderDisplayName,
                    uriString,
                    sourceType,
                    true,
                    0,
                    0,
                    now,
                    now
            );
            long folderId = folderDao.insert(folder);
            folder.id = folderId;

            // Trigger background indexing
            MediaRepository.scanFolder(context, folder, null);

            if (listener != null) listener.onSuccess(folder);
        });
    }

    public static void removeSharedFolder(Context context, FolderEntity folder) {
        if (folder == null) return;
        AppDatabase db = AppDatabase.getInstance(context);
        AppDatabase.databaseWriteExecutor.execute(() -> {
            Uri treeUri = Uri.parse(folder.treeUri);
            UriAccessManager.releasePersistablePermission(context, treeUri);
            db.folderDao().delete(folder);
            db.mediaDao().deleteByFolderId(folder.id);
        });
    }

    public interface OnFolderOperationListener {
        void onSuccess(FolderEntity folder);
        void onError(String message);
    }
}
