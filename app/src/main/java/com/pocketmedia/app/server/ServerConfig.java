package com.pocketmedia.app.server;

import android.content.Context;
import android.content.SharedPreferences;

public class ServerConfig {

    private static final String PREF_NAME = "pocketmedia_server_config";
    private static final String KEY_PORT = "server_port";
    private static final String KEY_AUTO_START = "auto_start";
    public static final int DEFAULT_PORT = 8080;

    public static int getPort(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getInt(KEY_PORT, DEFAULT_PORT);
    }

    public static void setPort(Context context, int port) {
        if (port < 1024 || port > 65535) {
            port = DEFAULT_PORT;
        }
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putInt(KEY_PORT, port).apply();
    }
}
