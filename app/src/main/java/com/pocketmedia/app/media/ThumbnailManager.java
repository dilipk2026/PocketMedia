package com.pocketmedia.app.media;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.util.LruCache;

import androidx.annotation.NonNull;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class ThumbnailManager {

    private static final int MEMORY_CACHE_SIZE = (int) (Runtime.getRuntime().maxMemory() / 1024 / 8); // 1/8th of available memory in KB
    private static final LruCache<String, Bitmap> memoryCache = new LruCache<String, Bitmap>(MEMORY_CACHE_SIZE) {
        @Override
        protected int sizeOf(@NonNull String key, @NonNull Bitmap bitmap) {
            return bitmap.getByteCount() / 1024;
        }
    };

    public static Bitmap getThumbnail(Context context, Uri uri, String mediaType, String cacheKey) {
        Bitmap cached = memoryCache.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        File cacheFile = getDiskCacheFile(context, cacheKey);
        if (cacheFile.exists()) {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inPreferredConfig = Bitmap.Config.RGB_565;
            Bitmap diskBitmap = BitmapFactory.decodeFile(cacheFile.getAbsolutePath(), options);
            if (diskBitmap != null) {
                memoryCache.put(cacheKey, diskBitmap);
                return diskBitmap;
            }
        }

        Bitmap generated = generateThumbnail(context, uri, mediaType);
        if (generated != null) {
            memoryCache.put(cacheKey, generated);
            com.pocketmedia.app.database.AppDatabase.databaseWriteExecutor.execute(() -> saveToDiskCache(cacheFile, generated));
        }
        return generated;
    }

    private static Bitmap generateThumbnail(Context context, Uri uri, String mediaType) {
        try {
            if ("VIDEO".equalsIgnoreCase(mediaType)) {
                MediaMetadataRetriever retriever = new MediaMetadataRetriever();
                try {
                    retriever.setDataSource(context, uri);
                    Bitmap frame = retriever.getFrameAtTime(1000000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
                    if (frame == null) {
                        frame = retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
                    }
                    if (frame != null) {
                        return Bitmap.createScaledBitmap(frame, 320, 240, true);
                    }
                } catch (Exception ignored) {
                } finally {
                    try {
                        retriever.release();
                    } catch (Exception ignored) {}
                }
            } else {
                try (InputStream is = context.getContentResolver().openInputStream(uri)) {
                    if (is != null) {
                        BitmapFactory.Options options = new BitmapFactory.Options();
                        options.inJustDecodeBounds = true;
                        BitmapFactory.decodeStream(is, null, options);

                        options.inSampleSize = calculateInSampleSize(options, 320, 320);
                        options.inJustDecodeBounds = false;
                        options.inPreferredConfig = Bitmap.Config.RGB_565;

                        try (InputStream is2 = context.getContentResolver().openInputStream(uri)) {
                            Bitmap sampled = BitmapFactory.decodeStream(is2, null, options);
                            if (sampled != null) return sampled;
                        }
                    }
                } catch (Exception ignored) {}
            }
        } catch (Exception ignored) {}

        return createFallbackThumbnail(mediaType);
    }

    private static Bitmap createFallbackThumbnail(String mediaType) {
        try {
            Bitmap fallback = Bitmap.createBitmap(320, 240, Bitmap.Config.RGB_565);
            android.graphics.Canvas canvas = new android.graphics.Canvas(fallback);
            android.graphics.Paint paint = new android.graphics.Paint();
            paint.setColor("VIDEO".equalsIgnoreCase(mediaType) ? 0xFF1E293B : 0xFF0F172A);
            canvas.drawRect(0, 0, 320, 240, paint);

            paint.setColor(0xFF6366F1);
            paint.setTextSize(48f);
            paint.setTextAlign(android.graphics.Paint.Align.CENTER);
            canvas.drawText("VIDEO".equalsIgnoreCase(mediaType) ? "🎬" : "📷", 160, 130, paint);
            return fallback;
        } catch (Exception e) {
            return null;
        }
    }

    private static int calculateInSampleSize(BitmapFactory.Options options, int reqWidth, int reqHeight) {
        final int height = options.outHeight;
        final int width = options.outWidth;
        int inSampleSize = 1;

        if (height > reqHeight || width > reqWidth) {
            final int halfHeight = height / 2;
            final int halfWidth = width / 2;
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }
        return inSampleSize;
    }

    private static File getDiskCacheFile(Context context, String cacheKey) {
        File cacheDir = new File(context.getCacheDir(), "thumbnails");
        if (!cacheDir.exists()) {
            cacheDir.mkdirs();
        }
        return new File(cacheDir, cacheKey.hashCode() + ".jpg");
    }

    private static void saveToDiskCache(File file, Bitmap bitmap) {
        try (FileOutputStream fos = new FileOutputStream(file)) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, fos);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static byte[] getThumbnailBytes(Context context, Uri uri, String mediaType, String cacheKey) {
        Bitmap bitmap = getThumbnail(context, uri, mediaType, cacheKey);
        if (bitmap == null) return null;
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, baos);
        return baos.toByteArray();
    }

    public static void clearCache(Context context) {
        memoryCache.evictAll();
        File cacheDir = new File(context.getCacheDir(), "thumbnails");
        if (cacheDir.exists() && cacheDir.isDirectory()) {
            File[] files = cacheDir.listFiles();
            if (files != null) {
                for (File f : files) {
                    f.delete();
                }
            }
        }
    }
}
