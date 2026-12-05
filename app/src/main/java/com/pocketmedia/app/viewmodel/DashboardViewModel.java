package com.pocketmedia.app.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.security.AuthManager;
import com.pocketmedia.app.server.MediaServerManager;
import com.pocketmedia.app.server.WebsiteServerManager;

public class DashboardViewModel extends AndroidViewModel {

    private final MediaServerManager mediaServerManager;
    private final WebsiteServerManager websiteServerManager;
    private final AppDatabase database;
    private final MutableLiveData<Boolean> hasOwnerPassword = new MutableLiveData<>(false);

    private final LiveData<Integer> photoCount;
    private final LiveData<Integer> videoCount;
    private final LiveData<Integer> audioCount;
    private final LiveData<Integer> totalMediaCount;
    private final LiveData<Long> totalStorageSizeBytes;
    private final LiveData<Integer> folderCount;
    private final LiveData<Integer> deviceCount;
    private final LiveData<Integer> blockedUserCount;
    private final LiveData<java.util.List<com.pocketmedia.app.database.ActivityLogEntity>> recentActivityLogs;

    public DashboardViewModel(@NonNull Application application) {
        super(application);
        mediaServerManager = MediaServerManager.getInstance(application);
        websiteServerManager = WebsiteServerManager.getInstance(application);
        database = AppDatabase.getInstance(application);

        photoCount = database.mediaDao().getImageCountLiveData();
        videoCount = database.mediaDao().getVideoCountLiveData();
        audioCount = database.mediaDao().getAudioCountLiveData();
        totalMediaCount = database.mediaDao().getTotalMediaCountLiveData();
        totalStorageSizeBytes = database.mediaDao().getTotalStorageSizeBytesLiveData();
        folderCount = database.folderDao().getFolderCount();
        deviceCount = database.deviceDao().getDeviceCount();
        blockedUserCount = database.userDao().getBlockedUserCount();
        recentActivityLogs = database.activityLogDao().getRecentLogsLiveData(5);
    }

    // Media Server Controls
    public LiveData<Boolean> isMediaServerRunning() { return mediaServerManager.getIsRunning(); }
    public LiveData<String> getMediaServerUrl() { return mediaServerManager.getServerUrl(); }
    public LiveData<Integer> getMediaServerPort() { return mediaServerManager.getServerPort(); }

    public void startMediaServer() { mediaServerManager.startServer(); }
    public void stopMediaServer() { mediaServerManager.stopServer(); }

    // Website Server Controls
    public LiveData<Boolean> isWebsiteServerRunning() { return websiteServerManager.getIsRunning(); }
    public LiveData<String> getWebsiteServerUrl() { return websiteServerManager.getServerUrl(); }
    public LiveData<Integer> getWebsiteServerPort() { return websiteServerManager.getServerPort(); }

    public void startWebsiteServer() { websiteServerManager.startServer(); }
    public void stopWebsiteServer() { websiteServerManager.stopServer(); }

    // Legacy delegates for backwards compatibility
    public LiveData<Boolean> isServerRunning() { return isMediaServerRunning(); }
    public LiveData<String> getServerUrl() { return getMediaServerUrl(); }
    public void startServer() { startMediaServer(); }
    public void stopServer() { stopMediaServer(); }

    public LiveData<Integer> getPhotoCount() { return photoCount; }
    public LiveData<Integer> getVideoCount() { return videoCount; }
    public LiveData<Integer> getAudioCount() { return audioCount; }
    public LiveData<Integer> getTotalMediaCount() { return totalMediaCount; }
    public LiveData<Long> getTotalStorageSizeBytes() { return totalStorageSizeBytes; }
    public LiveData<Integer> getFolderCount() { return folderCount; }
    public LiveData<Integer> getDeviceCount() { return deviceCount; }
    public LiveData<Integer> getBlockedUserCount() { return blockedUserCount; }
    public LiveData<java.util.List<com.pocketmedia.app.database.ActivityLogEntity>> getRecentActivityLogs() { return recentActivityLogs; }

    public LiveData<Boolean> getHasOwnerPassword() { return hasOwnerPassword; }

    public void checkPasswordStatus() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            boolean hasPass = AuthManager.hasOwnerPassword(getApplication());
            hasOwnerPassword.postValue(hasPass);
        });
    }
}
