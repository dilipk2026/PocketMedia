package com.pocketmedia.app.server;

import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.pocketmedia.app.network.LocalAddressManager;

public class MediaServerManager {

    private static volatile MediaServerManager INSTANCE;

    private final Context context;
    private final MutableLiveData<Boolean> isRunning = new MutableLiveData<>(false);
    private final MutableLiveData<String> serverUrl = new MutableLiveData<>("");
    private final MutableLiveData<String> serverIp = new MutableLiveData<>("");
    private final MutableLiveData<Integer> serverPort = new MutableLiveData<>(8080);
    private long serverStartTimeMs = 0;

    private MediaServerManager(Context context) {
        this.context = context.getApplicationContext();
    }

    public static MediaServerManager getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (MediaServerManager.class) {
                if (INSTANCE == null) {
                    INSTANCE = new MediaServerManager(context);
                }
            }
        }
        return INSTANCE;
    }

    public LiveData<Boolean> getIsRunning() { return isRunning; }
    public LiveData<String> getServerUrl() { return serverUrl; }
    public LiveData<String> getServerIp() { return serverIp; }
    public LiveData<Integer> getServerPort() { return serverPort; }

    public long getUptimeMs() {
        if (Boolean.TRUE.equals(isRunning.getValue()) && serverStartTimeMs > 0) {
            return System.currentTimeMillis() - serverStartTimeMs;
        }
        return 0;
    }

    public void startServer() {
        Intent intent = new Intent(context, MediaServerService.class);
        intent.setAction(MediaServerService.ACTION_START);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent);
        } else {
            context.startService(intent);
        }
    }

    public void stopServer() {
        Intent intent = new Intent(context, MediaServerService.class);
        intent.setAction(MediaServerService.ACTION_STOP);
        context.startService(intent);
    }

    public void restartServer() {
        stopServer();
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(this::startServer, 1000);
    }

    void onServerStarted(int port) {
        String ip = LocalAddressManager.getLocalIpAddress(context);
        String url = "http://" + ip + ":" + port;
        serverStartTimeMs = System.currentTimeMillis();

        new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
            serverIp.setValue(ip);
            serverPort.setValue(port);
            serverUrl.setValue(url);
            isRunning.setValue(true);
        });
    }

    void onServerStopped() {
        serverStartTimeMs = 0;
        new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
            isRunning.setValue(false);
            serverUrl.setValue("");
        });
    }
}
