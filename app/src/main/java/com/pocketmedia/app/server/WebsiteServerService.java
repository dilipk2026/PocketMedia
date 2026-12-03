package com.pocketmedia.app.server;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.pocketmedia.app.MainActivity;
import com.pocketmedia.app.R;
import com.pocketmedia.app.network.LocalAddressManager;

public class WebsiteServerService extends Service {

    public static final String ACTION_START = "com.pocketmedia.action.START_WEBSITE_SERVER";
    public static final String ACTION_STOP = "com.pocketmedia.action.STOP_WEBSITE_SERVER";
    private static final String CHANNEL_ID = "pocketmedia_website_server_channel";
    private static final int NOTIFICATION_ID = 1002;

    private WebsiteServer websiteServer;

    @Override
    public void onCreate() {
        super.onCreate();
        NanoHttpdLoggerFilter.applyFilter();
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopServerInternal();
            stopSelf();
            return START_NOT_STICKY;
        }

        startServerInternal();
        return START_STICKY;
    }

    private synchronized void startServerInternal() {
        if (websiteServer != null && websiteServer.isAlive()) {
            return;
        }

        int port = WebsiteServerConfig.getPort(this);
        try {
            websiteServer = new WebsiteServer(this, port);
            websiteServer.start();
            WebsiteServerManager.getInstance(this).onServerStarted(port);

            Notification notification = buildNotification(port);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
            } else {
                startForeground(NOTIFICATION_ID, notification);
            }
        } catch (Exception e) {
            e.printStackTrace();
            WebsiteServerManager.getInstance(this).onServerStopped();
            stopSelf();
        }
    }

    private synchronized void stopServerInternal() {
        if (websiteServer != null) {
            try {
                websiteServer.stop();
            } catch (Exception e) {
                e.printStackTrace();
            }
            websiteServer = null;
        }
        WebsiteServerManager.getInstance(this).onServerStopped();
        stopForeground(true);
    }

    private Notification buildNotification(int port) {
        String ip = LocalAddressManager.getLocalIpAddress(this);
        String url = "http://" + ip + ":" + port;

        Intent openIntent = new Intent(this, MainActivity.class);
        PendingIntent openPendingIntent = PendingIntent.getActivity(
                this, 0, openIntent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
        );

        Intent stopIntent = new Intent(this, WebsiteServerService.class);
        stopIntent.setAction(ACTION_STOP);
        PendingIntent stopPendingIntent = PendingIntent.getService(
                this, 1, stopIntent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
        );

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("PocketMedia Website Hosting Active")
                .setContentText("Hosting websites on " + url)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentIntent(openPendingIntent)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop Website Server", stopPendingIntent)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "PocketMedia Website Hosting Service",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Foreground notification for active local network website hosting server");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    @Override
    public void onDestroy() {
        stopServerInternal();
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
