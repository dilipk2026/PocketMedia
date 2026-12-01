package com.pocketmedia.app.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.server.ServerManager;

public class DashboardViewModel extends AndroidViewModel {

    private final ServerManager serverManager;
    private final AppDatabase database;

    public DashboardViewModel(@NonNull Application application) {
        super(application);
        serverManager = ServerManager.getInstance(application);
        database = AppDatabase.getInstance(application);
    }

    public LiveData<Boolean> isServerRunning() { return serverManager.getIsRunning(); }
    public LiveData<String> getServerUrl() { return serverManager.getServerUrl(); }
    public LiveData<String> getServerIp() { return serverManager.getServerIp(); }
    public LiveData<Integer> getServerPort() { return serverManager.getServerPort(); }

    public LiveData<Integer> getPhotoCount() { return database.mediaDao().getImageCountLiveData(); }
    public LiveData<Integer> getVideoCount() { return database.mediaDao().getVideoCountLiveData(); }
    public LiveData<Integer> getFolderCount() { return database.folderDao().getFolderCount(); }
    public LiveData<Integer> getDeviceCount() { return database.deviceDao().getDeviceCount(); }
    public LiveData<Integer> getBlockedUserCount() { return database.userDao().getBlockedUserCount(); }

    public void startServer() { serverManager.startServer(); }
    public void stopServer() { serverManager.stopServer(); }
    public void restartServer() { serverManager.restartServer(); }
}
