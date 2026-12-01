package com.pocketmedia.app.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;

import com.pocketmedia.app.media.ThumbnailManager;
import com.pocketmedia.app.security.AuthManager;
import com.pocketmedia.app.server.ServerConfig;
import com.pocketmedia.app.server.ServerManager;

public class SettingsViewModel extends AndroidViewModel {

    public SettingsViewModel(@NonNull Application application) {
        super(application);
    }

    public int getPort() {
        return ServerConfig.getPort(getApplication());
    }

    public void setPort(int port) {
        ServerConfig.setPort(getApplication(), port);
        ServerManager.getInstance(getApplication()).restartServer();
    }

    public boolean setPassword(String password) {
        return AuthManager.setOwnerPassword(getApplication(), password);
    }

    public boolean hasPassword() {
        return AuthManager.hasOwnerPassword(getApplication());
    }

    public void clearThumbnailCache() {
        ThumbnailManager.clearCache(getApplication());
    }
}
