package com.pocketmedia.app.viewmodel;

import android.app.Application;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.FolderEntity;
import com.pocketmedia.app.media.MediaRepository;
import com.pocketmedia.app.storage.FolderManager;

import java.util.List;

public class StorageViewModel extends AndroidViewModel {

    private final AppDatabase database;
    private final LiveData<List<FolderEntity>> allFolders;

    public StorageViewModel(@NonNull Application application) {
        super(application);
        database = AppDatabase.getInstance(application);
        allFolders = database.folderDao().getAllFoldersLiveData();
    }

    public LiveData<List<FolderEntity>> getAllFolders() {
        return allFolders;
    }

    public void addFolder(Uri treeUri, String sourceType, FolderManager.OnFolderOperationListener listener) {
        FolderManager.addSharedFolder(getApplication(), treeUri, sourceType, listener);
    }

    public void removeFolder(FolderEntity folder) {
        FolderManager.removeSharedFolder(getApplication(), folder);
    }

    public void rescanFolder(FolderEntity folder, MediaRepository.OnScanCompleteListener listener) {
        MediaRepository.scanFolder(getApplication(), folder, listener);
    }

    public void rescanAllFolders(MediaRepository.OnScanCompleteListener listener) {
        MediaRepository.scanAllFolders(getApplication(), listener);
    }

    public void toggleFolderEnabled(FolderEntity folder) {
        folder.isEnabled = !folder.isEnabled;
        AppDatabase.databaseWriteExecutor.execute(() -> database.folderDao().update(folder));
    }
}
