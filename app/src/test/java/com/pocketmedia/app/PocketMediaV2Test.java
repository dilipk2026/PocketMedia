package com.pocketmedia.app;

import com.pocketmedia.app.database.FavoriteEntity;
import com.pocketmedia.app.database.PlaybackHistoryEntity;
import com.pocketmedia.app.database.SettingsEntity;

import org.junit.Test;

import static org.junit.Assert.*;

public class PocketMediaV2Test {

    @Test
    public void testFavoriteEntity() {
        long userId = 1;
        long mediaId = 100;
        long now = System.currentTimeMillis();

        FavoriteEntity favorite = new FavoriteEntity(userId, mediaId, now);
        assertEquals(userId, favorite.userId);
        assertEquals(mediaId, favorite.mediaId);
        assertEquals(now, favorite.createdAt);
    }

    @Test
    public void testPlaybackHistoryEntity() {
        long userId = 1;
        long mediaId = 101;
        long positionMs = 45000;
        long durationMs = 120000;
        long now = System.currentTimeMillis();

        PlaybackHistoryEntity history = new PlaybackHistoryEntity(userId, mediaId, positionMs, durationMs, now);
        assertEquals(userId, history.userId);
        assertEquals(mediaId, history.mediaId);
        assertEquals(positionMs, history.positionMs);
        assertEquals(durationMs, history.durationMs);
    }

    @Test
    public void testSettingsDefaults() {
        SettingsEntity settings = new SettingsEntity(null, null, null, null, null, false, 0, System.currentTimeMillis());
        assertEquals("PocketMedia Cloud", settings.websiteTitle);
        assertEquals("Welcome to PocketMedia Personal Cloud", settings.welcomeMessage);
        assertEquals("#6366f1", settings.accentColor);
        assertEquals("date-desc", settings.defaultSort);
        assertEquals("grid", settings.galleryLayout);
        assertFalse(settings.enableUploads);
        assertEquals(100L * 1024 * 1024, settings.maxUploadSizeBytes);
    }
}
