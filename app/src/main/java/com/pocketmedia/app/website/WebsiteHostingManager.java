package com.pocketmedia.app.website;

import android.content.Context;
import android.net.Uri;

import androidx.documentfile.provider.DocumentFile;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.WebsiteEntity;
import com.pocketmedia.app.security.SessionManager;

import fi.iki.elonen.NanoHTTPD;
import fi.iki.elonen.NanoHTTPD.IHTTPSession;
import fi.iki.elonen.NanoHTTPD.Response;
import fi.iki.elonen.NanoHTTPD.Response.Status;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;

public class WebsiteHostingManager {

    public static Response serveWebsitePortal(Context context, IHTTPSession session) {
        AppDatabase db = AppDatabase.getInstance(context);
        List<WebsiteEntity> sites = db.websiteDao().getEnabledWebsitesSync();

        if (sites == null || sites.isEmpty()) {
            String html = "<html><head><title>PocketMedia Website Portal</title>" +
                    "<meta name='viewport' content='width=device-width, initial-scale=1.0'>" +
                    "<style>body{font-family:-apple-system,BlinkMacSystemFont,Segoe UI,Roboto,sans-serif;background:#0f172a;color:#f8fafc;padding:32px;text-align:center;}" +
                    ".card{background:#1e293b;max-width:500px;margin:40px auto;padding:32px;border-radius:16px;box-shadow:0 10px 25px rgba(0,0,0,0.5);}" +
                    "h1{color:#6366f1;margin-bottom:8px;}p{color:#94a3b8;font-size:15px;line-height:1.6;}</style></head>" +
                    "<body><div class='card'><h1>🌐 PocketMedia Web Hosting</h1>" +
                    "<p>No active local websites are hosted yet.</p>" +
                    "<p>Open the <b>PocketMedia App</b> on your Android device and tap <b>+ Host Website</b> to select your website folder.</p></div></body></html>";
            return NanoHTTPD.newFixedLengthResponse(Status.OK, "text/html; charset=utf-8", html);
        }

        if (sites.size() == 1) {
            String slug = sites.get(0).slug;
            Response redirect = NanoHTTPD.newFixedLengthResponse(Status.REDIRECT, "text/html", "Redirecting...");
            redirect.addHeader("Location", "/sites/" + slug + "/");
            return redirect;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("<html><head><title>PocketMedia Hosted Websites</title>")
                .append("<meta name='viewport' content='width=device-width, initial-scale=1.0'>")
                .append("<style>body{font-family:-apple-system,BlinkMacSystemFont,Segoe UI,Roboto,sans-serif;background:#0f172a;color:#f8fafc;padding:24px;}")
                .append(".container{max-width:700px;margin:0 auto;}.header{margin-bottom:24px;}h1{color:#6366f1;margin:0 0 8px 0;}")
                .append(".site-card{background:#1e293b;border-radius:12px;padding:20px;margin-bottom:16px;display:flex;justify-content:space-between;align-items:center;}")
                .append(".site-title{font-size:18px;font-weight:bold;color:#f8fafc;text-decoration:none;}.site-desc{color:#94a3b8;font-size:13px;margin-top:4px;}")
                .append(".btn{background:#6366f1;color:#fff;padding:8px 16px;border-radius:8px;text-decoration:none;font-size:14px;font-weight:bold;}</style></head><body>")
                .append("<div class='container'><div class='header'><h1>🌐 PocketMedia Hosted Sites</h1><p style='color:#94a3b8'>Select a website to visit on your local network:</p></div>");

        for (WebsiteEntity site : sites) {
            sb.append("<div class='site-card'><div>")
                    .append("<a href='/sites/").append(site.slug).append("/' class='site-title'>").append(sanitizeHtml(site.name)).append("</a>")
                    .append("<div class='site-desc'>").append(sanitizeHtml(site.description != null ? site.description : "/sites/" + site.slug + "/")).append("</div>")
                    .append("</div><a href='/sites/").append(site.slug).append("/' class='btn'>Open Site &rarr;</a></div>");
        }

        sb.append("</div></body></html>");
        return NanoHTTPD.newFixedLengthResponse(Status.OK, "text/html; charset=utf-8", sb.toString());
    }

    public static Response serveHostedWebsite(Context context, IHTTPSession session, SessionManager.SessionInfo sessionInfo) {
        String uri = session.getUri();
        if (!uri.startsWith("/sites/")) {
            return NanoHTTPD.newFixedLengthResponse(Status.NOT_FOUND, "text/plain", "404 Not Found");
        }

        // Parse slug and subpath from /sites/{slug}/...
        String pathWithoutPrefix = uri.substring("/sites/".length());
        int firstSlash = pathWithoutPrefix.indexOf('/');
        String slug;
        String subpath;

        if (firstSlash == -1) {
            slug = pathWithoutPrefix.trim();
            subpath = "";
        } else {
            slug = pathWithoutPrefix.substring(0, firstSlash).trim();
            subpath = pathWithoutPrefix.substring(firstSlash + 1).trim();
        }

        if (slug.isEmpty()) {
            return NanoHTTPD.newFixedLengthResponse(Status.BAD_REQUEST, "text/plain", "400 Bad Request - Missing site slug");
        }

        AppDatabase db = AppDatabase.getInstance(context);
        WebsiteEntity site = db.websiteDao().getBySlugSync(slug);
        if (site == null || !site.isEnabled) {
            return NanoHTTPD.newFixedLengthResponse(Status.NOT_FOUND, "text/html; charset=utf-8",
                    "<html><body style='font-family:sans-serif;padding:32dp;'><h2>404 Website Not Found</h2><p>The requested site '<b>" + sanitizeHtml(slug) + "</b>' is either disabled or does not exist.</p></body></html>");
        }

        // Authentication check for private sites
        if (!site.isPublic && (sessionInfo == null || sessionInfo.user == null)) {
            return NanoHTTPD.newFixedLengthResponse(Status.UNAUTHORIZED, "text/html; charset=utf-8",
                    "<html><body style='font-family:sans-serif;padding:32dp;'><h2>401 Authentication Required</h2><p>This local website is private. Please sign in to PocketMedia to access it.</p></body></html>");
        }

        if (subpath.isEmpty() || subpath.equals("/")) {
            subpath = site.indexFile != null ? site.indexFile : "index.html";
        }

        // Anti-Path Traversal Check
        if (subpath.contains("..") || subpath.contains(":\\") || subpath.startsWith("/")) {
            return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "text/plain", "403 Forbidden - Invalid file path");
        }

        // Update last accessed time asynchronously
        AppDatabase.databaseWriteExecutor.execute(() -> {
            site.lastAccessedAt = System.currentTimeMillis();
            db.websiteDao().update(site);
        });

        // 1. Check managed filesystem path if available
        if (site.managedPath != null && !site.managedPath.trim().isEmpty()) {
            File rootDir = new File(site.managedPath);
            File requestedFile = new File(rootDir, subpath);

            try {
                String canonicalRoot = rootDir.getCanonicalPath();
                String canonicalRequested = requestedFile.getCanonicalPath();
                if (!canonicalRequested.startsWith(canonicalRoot)) {
                    return NanoHTTPD.newFixedLengthResponse(Status.FORBIDDEN, "text/plain", "403 Forbidden - Path traversal blocked");
                }

                if (requestedFile.isDirectory()) {
                    requestedFile = new File(requestedFile, site.indexFile != null ? site.indexFile : "index.html");
                }

                if (requestedFile.exists() && requestedFile.isFile()) {
                    InputStream fis = new FileInputStream(requestedFile);
                    String mimeType = getMimeType(requestedFile.getName());
                    Response response = NanoHTTPD.newFixedLengthResponse(Status.OK, mimeType, fis, requestedFile.length());
                    response.addHeader("Cache-Control", "no-cache");
                    return response;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        // 2. Check SAF Tree URI if managed path didn't resolve
        if (site.rootTreeUri != null && !site.rootTreeUri.trim().isEmpty()) {
            try {
                Uri treeUri = Uri.parse(site.rootTreeUri);
                DocumentFile rootDoc = DocumentFile.fromTreeUri(context, treeUri);
                if (rootDoc != null && rootDoc.exists()) {
                    DocumentFile targetDoc = resolveSafFile(rootDoc, subpath);
                    if (targetDoc != null && targetDoc.exists() && targetDoc.isFile()) {
                        InputStream is = context.getContentResolver().openInputStream(targetDoc.getUri());
                        String mimeType = getMimeType(targetDoc.getName());
                        long length = targetDoc.length();
                        Response response = length > 0
                                ? NanoHTTPD.newFixedLengthResponse(Status.OK, mimeType, is, length)
                                : NanoHTTPD.newChunkedResponse(Status.OK, mimeType, is);
                        response.addHeader("Cache-Control", "no-cache");
                        return response;
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        // 3. SPA Fallback if configured
        if (site.spaFallback) {
            return serveSpaIndexFallback(context, site);
        }

        return NanoHTTPD.newFixedLengthResponse(Status.NOT_FOUND, "text/plain", "404 File Not Found: " + subpath);
    }

    private static DocumentFile resolveSafFile(DocumentFile current, String relativePath) {
        if (current == null || relativePath == null) return null;
        String[] parts = relativePath.split("/");
        DocumentFile pointer = current;
        for (String part : parts) {
            if (part.isEmpty() || part.equals(".")) continue;
            if (part.equals("..")) return null; // Path traversal attempt

            DocumentFile child = pointer.findFile(part);
            if (child == null) {
                return null;
            }
            pointer = child;
        }
        return pointer;
    }

    private static Response serveSpaIndexFallback(Context context, WebsiteEntity site) {
        String indexName = site.indexFile != null ? site.indexFile : "index.html";
        if (site.managedPath != null) {
            File indexFile = new File(site.managedPath, indexName);
            if (indexFile.exists() && indexFile.isFile()) {
                try {
                    InputStream fis = new FileInputStream(indexFile);
                    return NanoHTTPD.newFixedLengthResponse(Status.OK, "text/html; charset=utf-8", fis, indexFile.length());
                } catch (Exception ignored) {}
            }
        }
        if (site.rootTreeUri != null) {
            try {
                DocumentFile rootDoc = DocumentFile.fromTreeUri(context, Uri.parse(site.rootTreeUri));
                if (rootDoc != null) {
                    DocumentFile indexDoc = rootDoc.findFile(indexName);
                    if (indexDoc != null && indexDoc.isFile()) {
                        InputStream is = context.getContentResolver().openInputStream(indexDoc.getUri());
                        return NanoHTTPD.newFixedLengthResponse(Status.OK, "text/html; charset=utf-8", is, indexDoc.length());
                    }
                }
            } catch (Exception ignored) {}
        }
        return NanoHTTPD.newFixedLengthResponse(Status.NOT_FOUND, "text/plain", "404 Index Not Found");
    }

    public static String getMimeType(String fileName) {
        if (fileName == null) return "application/octet-stream";
        String lower = fileName.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".html") || lower.endsWith(".htm")) return "text/html; charset=utf-8";
        if (lower.endsWith(".css")) return "text/css; charset=utf-8";
        if (lower.endsWith(".js") || lower.endsWith(".mjs")) return "application/javascript; charset=utf-8";
        if (lower.endsWith(".json")) return "application/json; charset=utf-8";
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".webp")) return "image/webp";
        if (lower.endsWith(".gif")) return "image/gif";
        if (lower.endsWith(".svg")) return "image/svg+xml";
        if (lower.endsWith(".ico")) return "image/x-icon";
        if (lower.endsWith(".woff")) return "font/woff";
        if (lower.endsWith(".woff2")) return "font/woff2";
        if (lower.endsWith(".ttf")) return "font/ttf";
        if (lower.endsWith(".otf")) return "font/otf";
        if (lower.endsWith(".pdf")) return "application/pdf";
        if (lower.endsWith(".xml")) return "application/xml; charset=utf-8";
        if (lower.endsWith(".txt")) return "text/plain; charset=utf-8";
        return "application/octet-stream";
    }

    private static String sanitizeHtml(String input) {
        if (input == null) return "";
        return input.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
