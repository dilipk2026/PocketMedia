package com.pocketmedia.app.media;

import android.content.Context;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.PlaylistEntity;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class PlaylistManager {

    private static final Gson gson = new Gson();

    public static long createPlaylist(Context context, String name, String description, List<Long> mediaIds) {
        AppDatabase db = AppDatabase.getInstance(context);
        long now = System.currentTimeMillis();
        String json = gson.toJson(mediaIds != null ? mediaIds : new ArrayList<Long>());
        long coverId = (mediaIds != null && !mediaIds.isEmpty()) ? mediaIds.get(0) : 0;

        PlaylistEntity entity = new PlaylistEntity(name, description, coverId, json, now, now);
        return db.playlistDao().insert(entity);
    }

    public static List<Long> getMediaIdsFromPlaylist(PlaylistEntity playlist) {
        if (playlist == null || playlist.mediaIdsJson == null) return new ArrayList<>();
        Type type = new TypeToken<List<Long>>(){}.getType();
        try {
            List<Long> list = gson.fromJson(playlist.mediaIdsJson, type);
            return list != null ? list : new ArrayList<>();
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }
}
