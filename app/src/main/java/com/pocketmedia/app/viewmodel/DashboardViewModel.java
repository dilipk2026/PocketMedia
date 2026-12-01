package com.pocketmedia.app.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.security.AuthManager;
import com.pocketmedia.app.server.ServerManager;

public class DashboardViewModel extends AndroidViewModel {

    private final ServerManager serverManager;
    private final AppDatabase database;
    private final MutableLiveData<Boolean> hasOwnerPassword = new MutableLiveData<>(false);

    private final LiveData<Integer> photoCount;
    private final LiveData<Integer> videoCount;
    private final LiveData<Integer> folderCount;
    private final LiveData<Integer> deviceCount;
    private final LiveData<Integer> blockedUserCount;

    public DashboardViewModel(@NonNull Application application) {
        super(application);
        serverManager = ServerManager.getInstance(application);
        database = AppDatabase.getInstance(application);

        photoCount = database.mediaDao().getImageCountLiveData();
        videoCount = database.mediaDao().getVideoCountLiveData();
        folderCount = database.folderDao().getFolderCount();
        deviceCount = database.deviceDao().getDeviceCount();
        blockedUserCount = database.userDao().getBlockedUserCount();
    }

    public LiveData<Boolean> isServerRunning() { return serverManager.getIsRunning(); }
    public LiveData<String> getServerUrl() { return serverManager.getServerUrl(); }
    public LiveData<String> getServerIp() { return serverManager.getServerIp(); }
    public LiveData<Integer> getServerPort() { return serverManager.getServerPort(); }

    public LiveData<Integer> getPhotoCount() { return photoCount; }
    public LiveData<Integer> getVideoCount() { return videoCount; }
    public LiveData<Integer> getFolderCount() { return folderCount; }
    public LiveData<Integer> getDeviceCount() { return deviceCount; }
    public LiveData<Integer> getBlockedUserCount() { return blockedUserCount; }

    public LiveData<Boolean> getHasOwnerPassword() { return hasOwnerPassword; }

    public void checkPasswordStatus() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            boolean hasPass = AuthManager.hasOwnerPassword(getApplication());
            hasOwnerPassword.postValue(hasPass);
        });
    }

    public void startServer() { serverManager.startServer(); }
    public void stopServer() { serverManager.stopServer(); }
    public void restartServer() { serverManager.restartServer(); }
}
