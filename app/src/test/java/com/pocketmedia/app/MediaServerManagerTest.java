package com.pocketmedia.app;

import com.pocketmedia.app.server.MediaServerConfig;
import com.pocketmedia.app.server.WebsiteServerConfig;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

public class MediaServerManagerTest {

    @Test
    public void testServerPortsAreIndependent() {
        int mediaPort = MediaServerConfig.DEFAULT_PORT;
        int websitePort = WebsiteServerConfig.DEFAULT_PORT;

        assertEquals(8080, mediaPort);
        assertEquals(8081, websitePort);
        assertNotEquals(mediaPort, websitePort);
    }
}
