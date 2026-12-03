package com.pocketmedia.app.server;

import android.content.Context;

import com.pocketmedia.app.security.SecurityManager;
import com.pocketmedia.app.security.SessionManager;

import fi.iki.elonen.NanoHTTPD;
import fi.iki.elonen.NanoHTTPD.IHTTPSession;
import fi.iki.elonen.NanoHTTPD.Response;
import fi.iki.elonen.NanoHTTPD.Response.Status;

import java.util.Map;

public class RequestRouter {

    public static Response routeRequest(Context context, IHTTPSession session) {
        String uri = session.getUri();
        String method = session.getMethod().name();

        // Handle CORS OPTIONS preflight
        if ("OPTIONS".equalsIgnoreCase(method)) {
            Response response = NanoHTTPD.newFixedLengthResponse(Status.OK, "text/plain", "");
            addCorsHeaders(response);
            return response;
        }

        // Path traversal check
        if (!SecurityManager.isPathTraversalSafe(uri)) {
            Response response = NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "text/plain", "403 Forbidden - Invalid Path");
            addCorsHeaders(response);
            return response;
        }

        // Extract token
        String token = extractToken(session);
        SessionManager.SessionInfo sessionInfo = null;
        if (token != null) {
            sessionInfo = SessionManager.validateToken(context, token);
        }

        Response response;
        if (uri.startsWith("/sites/")) {
            response = com.pocketmedia.app.website.WebsiteHostingManager.serveHostedWebsite(context, session, sessionInfo);
        } else if (uri.startsWith("/api/stream")) {
            response = StreamController.serveMediaStream(context, session, sessionInfo);
        } else if (uri.startsWith("/api/download-zip")) {
            response = DownloadController.serveZipDownload(context, session, sessionInfo);
        } else if (uri.startsWith("/api/download")) {
            response = DownloadController.serveSingleDownload(context, session, sessionInfo);
        } else if (uri.startsWith("/api/")) {
            response = ApiController.handleApiRequest(context, session, sessionInfo);
        } else {
            response = WebController.serveWebAsset(context, session);
        }

        addCorsHeaders(response);
        return response;
    }

    private static String extractToken(IHTTPSession session) {
        Map<String, String> headers = session.getHeaders();
        String authHeader = headers.get("authorization");
        if (authHeader == null) authHeader = headers.get("Authorization");

        if (authHeader != null && authHeader.toLowerCase().startsWith("bearer ")) {
            return authHeader.substring(7).trim();
        }

        Map<String, String> parms = session.getParms();
        if (parms.containsKey("token")) {
            return parms.get("token");
        }

        return null;
    }

    private static void addCorsHeaders(Response response) {
        if (response != null) {
            response.addHeader("Access-Control-Allow-Origin", "*");
            response.addHeader("Access-Control-Allow-Methods", "GET, POST, OPTIONS, HEAD");
            response.addHeader("Access-Control-Allow-Headers", "Authorization, Content-Type, Range");
        }
    }
}
