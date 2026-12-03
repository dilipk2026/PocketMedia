package com.pocketmedia.app;

import com.pocketmedia.app.database.PlaylistEntity;
import com.pocketmedia.app.media.PlaylistManager;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

public class PlaylistManagerTest {

    @Test
    public void testGetMediaIdsFromPlaylist_ParsesJsonArray() {
        PlaylistEntity entity = new PlaylistEntity("Test Playlist", "Desc", 1, "[10, 20, 30]", System.currentTimeMillis(), System.currentTimeMillis());
        List<Long> ids = PlaylistManager.getMediaIdsFromPlaylist(entity);
        assertEquals(3, ids.size());
        assertEquals(Long.valueOf(10), ids.get(0));
        assertEquals(Long.valueOf(20), ids.get(1));
        assertEquals(Long.valueOf(30), ids.get(2));
    }
}
