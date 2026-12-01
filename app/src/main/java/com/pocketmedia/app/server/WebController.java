package com.pocketmedia.app.server;

import android.content.Context;
import android.content.res.AssetManager;

import fi.iki.elonen.NanoHTTPD;
import fi.iki.elonen.NanoHTTPD.IHTTPSession;
import fi.iki.elonen.NanoHTTPD.Response;
import fi.iki.elonen.NanoHTTPD.Response.Status;

import java.io.InputStream;

public class WebController {

    public static Response serveWebAsset(Context context, IHTTPSession session) {
        String uri = session.getUri();
        if (uri.equals("/") || uri.isEmpty()) {
            uri = "/index.html";
        }

        String assetPath = "web" + uri;
        AssetManager assetManager = context.getAssets();

        try {
            InputStream is = assetManager.open(assetPath);
            String mimeType = getMimeType(uri);
            int available = is.available();
            Response response = available > 0
                    ? NanoHTTPD.newFixedLengthResponse(Status.OK, mimeType, is, available)
                    : NanoHTTPD.newChunkedResponse(Status.OK, mimeType, is);
            response.addHeader("Cache-Control", "no-cache, no-store, must-revalidate");
            return response;
        } catch (Exception e) {
            // Fallback to index.html for SPA client-side routing if asset not found
            try {
                InputStream is = assetManager.open("web/index.html");
                int available = is.available();
                return available > 0
                        ? NanoHTTPD.newFixedLengthResponse(Status.OK, "text/html", is, available)
                        : NanoHTTPD.newChunkedResponse(Status.OK, "text/html", is);
            } catch (Exception ex) {
                return NanoHTTPD.newFixedLengthResponse(Status.NOT_FOUND, "text/plain", "404 Not Found");
            }
        }
    }

    private static String getMimeType(String uri) {
        String lower = uri.toLowerCase();
        if (lower.endsWith(".html")) return "text/html; charset=utf-8";
        if (lower.endsWith(".css")) return "text/css; charset=utf-8";
        if (lower.endsWith(".js")) return "application/javascript; charset=utf-8";
        if (lower.endsWith(".json")) return "application/json; charset=utf-8";
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".svg")) return "image/svg+xml";
        if (lower.endsWith(".ico")) return "image/x-icon";
        if (lower.endsWith(".woff2")) return "font/woff2";
        return "application/octet-stream";
    }
}
