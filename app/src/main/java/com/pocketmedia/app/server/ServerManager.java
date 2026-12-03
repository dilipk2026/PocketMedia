package com.pocketmedia.app.server;

import android.content.Context;

import androidx.lifecycle.LiveData;

public class ServerManager {

    private static volatile ServerManager INSTANCE;
    private final Context context;

    private ServerManager(Context context) {
        this.context = context.getApplicationContext();
    }

    public static ServerManager getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (ServerManager.class) {
                if (INSTANCE == null) {
                    INSTANCE = new ServerManager(context);
                }
            }
        }
        return INSTANCE;
    }

    public LiveData<Boolean> getIsRunning() {
        return MediaServerManager.getInstance(context).getIsRunning();
    }

    public LiveData<String> getServerUrl() {
        return MediaServerManager.getInstance(context).getServerUrl();
    }

    public LiveData<String> getServerIp() {
        return MediaServerManager.getInstance(context).getServerIp();
    }

    public LiveData<Integer> getServerPort() {
        return MediaServerManager.getInstance(context).getServerPort();
    }

    public long getUptimeMs() {
        return MediaServerManager.getInstance(context).getUptimeMs();
    }

    public void startServer() {
        MediaServerManager.getInstance(context).startServer();
    }

    public void stopServer() {
        MediaServerManager.getInstance(context).stopServer();
    }

    public void restartServer() {
        MediaServerManager.getInstance(context).restartServer();
    }
}
