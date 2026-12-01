package com.pocketmedia.app.server;

import android.content.Context;

import fi.iki.elonen.NanoHTTPD;

public class MediaServer extends NanoHTTPD {

    private final Context context;

    public MediaServer(Context context, int port) {
        super(port);
        this.context = context.getApplicationContext();
    }

    @Override
    public Response serve(IHTTPSession session) {
        try {
            return RequestRouter.routeRequest(context, session);
        } catch (Exception e) {
            e.printStackTrace();
            return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "Internal Server Error: " + e.getMessage());
        }
    }
}
