package com.pocketmedia.app;

import com.pocketmedia.app.website.WebsiteHostingManager;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class WebsiteHostingTest {

    @Test
    public void testGetMimeType_ResolvesStandardWebFormats() {
        assertEquals("text/html; charset=utf-8", WebsiteHostingManager.getMimeType("index.html"));
        assertEquals("text/css; charset=utf-8", WebsiteHostingManager.getMimeType("style.css"));
        assertEquals("application/javascript; charset=utf-8", WebsiteHostingManager.getMimeType("app.js"));
        assertEquals("application/json; charset=utf-8", WebsiteHostingManager.getMimeType("data.json"));
        assertEquals("image/png", WebsiteHostingManager.getMimeType("logo.png"));
        assertEquals("image/svg+xml", WebsiteHostingManager.getMimeType("icon.svg"));
        assertEquals("font/woff2", WebsiteHostingManager.getMimeType("font.woff2"));
        assertEquals("application/pdf", WebsiteHostingManager.getMimeType("document.pdf"));
    }

    @Test
    public void testGetMimeType_HandlesUnknownExtensions() {
        assertEquals("application/octet-stream", WebsiteHostingManager.getMimeType("file.unknown"));
        assertEquals("application/octet-stream", WebsiteHostingManager.getMimeType(null));
    }
}
