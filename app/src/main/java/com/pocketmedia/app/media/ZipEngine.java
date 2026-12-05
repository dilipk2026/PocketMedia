package com.pocketmedia.app.media;

import android.content.Context;
import android.net.Uri;

import com.pocketmedia.app.database.MediaEntity;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class ZipEngine {

    public interface ZipProgressListener {
        void onProgress(int current, int total, String currentFileName);
        default boolean isCancelled() { return false; }
    }

    public static void createZipArchive(Context context, List<MediaEntity> mediaList, OutputStream outputStream, ZipProgressListener listener) throws Exception {
        if (mediaList == null || mediaList.isEmpty()) {
            throw new IllegalArgumentException("No media files selected for ZIP archive");
        }

        Set<String> entryNames = new HashSet<>();
        try (ZipOutputStream zos = new ZipOutputStream(new java.io.BufferedOutputStream(outputStream))) {
            byte[] buffer = new byte[16384];
            int total = mediaList.size();

            for (int i = 0; i < total; i++) {
                if (listener != null && listener.isCancelled()) {
                    throw new java.util.concurrent.CancellationException("ZIP archive creation was cancelled.");
                }
                
                MediaEntity media = mediaList.get(i);
                if (listener != null) {
                    listener.onProgress(i + 1, total, media.displayName);
                }

                String safeName = sanitizeEntryName(media.displayName);
                String entryName = safeName;
                int counter = 1;
                while (entryNames.contains(entryName)) {
                    int dotIndex = safeName.lastIndexOf('.');
                    if (dotIndex != -1) {
                        entryName = safeName.substring(0, dotIndex) + "_" + counter + safeName.substring(dotIndex);
                    } else {
                        entryName = safeName + "_" + counter;
                    }
                    counter++;
                }
                entryNames.add(entryName);

                ZipEntry entry = new ZipEntry(entryName);
                entry.setTime(media.modifiedAt > 0 ? media.modifiedAt : System.currentTimeMillis());
                zos.putNextEntry(entry);

                try (InputStream is = context.getContentResolver().openInputStream(Uri.parse(media.documentUri))) {
                    if (is == null) {
                        throw new java.io.IOException("Unreadable SAF document, null InputStream for: " + media.displayName);
                    }
                    int len;
                    while ((len = is.read(buffer)) > 0) {
                        zos.write(buffer, 0, len);
                    }
                } catch (Exception e) {
                    throw new java.io.IOException("Failed to read and archive file: " + media.displayName, e);
                }

                zos.closeEntry();
            }
            zos.finish();
        }
    }

    public static String sanitizeEntryName(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "unnamed_file";
        }
        String clean = name.replace('\\', '/');
        clean = new java.io.File(clean).getName();
        clean = clean.replaceAll("[\\\\/:*?\"<>|\\x00-\\x1F]", "_");
        clean = clean.replace("..", "_");
        while (clean.startsWith("/")) {
            clean = clean.substring(1);
        }
        return clean.trim();
    }
}
