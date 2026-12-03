package com.pocketmedia.app.server;

import android.content.Context;

import com.pocketmedia.app.website.WebsiteHostingManager;

import fi.iki.elonen.NanoHTTPD;

public class WebsiteServer extends NanoHTTPD {

    private final Context context;

    static {
        NanoHttpdLoggerFilter.applyFilter();
    }

    public WebsiteServer(Context context, int port) {
        super(port);
        NanoHttpdLoggerFilter.applyFilter();
        this.context = context.getApplicationContext();
    }

    @Override
    public Response serve(IHTTPSession session) {
        try {
            String uri = session.getUri();
            // Handle CORS OPTIONS preflight
            if ("OPTIONS".equalsIgnoreCase(session.getMethod().name())) {
                Response response = newFixedLengthResponse(Response.Status.OK, "text/plain", "");
                response.addHeader("Access-Control-Allow-Origin", "*");
                response.addHeader("Access-Control-Allow-Methods", "GET, POST, OPTIONS, HEAD");
                response.addHeader("Access-Control-Allow-Headers", "Content-Type");
                return response;
            }

            if (uri.equals("/") || uri.isEmpty()) {
                // Return Website Portal Homepage or first active site redirect
                Response res = WebsiteHostingManager.serveWebsitePortal(context, session);
                res.addHeader("Access-Control-Allow-Origin", "*");
                return res;
            }

            Response res = WebsiteHostingManager.serveHostedWebsite(context, session, null);
            res.addHeader("Access-Control-Allow-Origin", "*");
            return res;
        } catch (Exception e) {
            e.printStackTrace();
            return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "Internal Server Error: " + e.getMessage());
        }
    }
}
