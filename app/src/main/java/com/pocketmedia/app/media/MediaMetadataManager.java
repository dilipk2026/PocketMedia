package com.pocketmedia.app.media;

import android.content.Context;
import android.media.MediaMetadataRetriever;
import android.net.Uri;

public class MediaMetadataManager {

    public static class MediaDetails {
        public long durationMs;
        public int width;
        public int height;

        public MediaDetails(long durationMs, int width, int height) {
            this.durationMs = durationMs;
            this.width = width;
            this.height = height;
        }
    }

    public static MediaDetails extractVideoMetadata(Context context, Uri uri) {
        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(context, uri);
            String durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            String widthStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH);
            String heightStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT);

            long durationMs = durationStr != null ? Long.parseLong(durationStr) : 0;
            int width = widthStr != null ? Integer.parseInt(widthStr) : 0;
            int height = heightStr != null ? Integer.parseInt(heightStr) : 0;

            return new MediaDetails(durationMs, width, height);
        } catch (Exception e) {
            return new MediaDetails(0, 0, 0);
        } finally {
            try {
                retriever.release();
            } catch (Exception ignored) {}
        }
    }

    public static MediaDetails extractAudioMetadata(Context context, Uri uri) {
        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(context, uri);
            String durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            long durationMs = durationStr != null ? Long.parseLong(durationStr) : 0;
            return new MediaDetails(durationMs, 0, 0);
        } catch (Exception e) {
            return new MediaDetails(0, 0, 0);
        } finally {
            try {
                retriever.release();
            } catch (Exception ignored) {}
        }
    }

    public static MediaDetails extractImageMetadata(Context context, Uri uri) {
        try (java.io.InputStream is = context.getContentResolver().openInputStream(uri)) {
            if (is != null) {
                android.graphics.BitmapFactory.Options options = new android.graphics.BitmapFactory.Options();
                options.inJustDecodeBounds = true;
                android.graphics.BitmapFactory.decodeStream(is, null, options);
                return new MediaDetails(0, options.outWidth > 0 ? options.outWidth : 0, options.outHeight > 0 ? options.outHeight : 0);
            }
        } catch (Exception ignored) {}
        return new MediaDetails(0, 0, 0);
    }
}
