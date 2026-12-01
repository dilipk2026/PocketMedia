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
            Bitmap diskBitmap = BitmapFactory.decodeFile(cacheFile.getAbsolutePath());
            if (diskBitmap != null) {
                memoryCache.put(cacheKey, diskBitmap);
                return diskBitmap;
            }
        }

        Bitmap generated = generateThumbnail(context, uri, mediaType);
        if (generated != null) {
            memoryCache.put(cacheKey, generated);
            saveToDiskCache(cacheFile, generated);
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
                    if (frame != null) {
                        return Bitmap.createScaledBitmap(frame, 320, 240, true);
                    }
                } finally {
                    try {
                        retriever.release();
                    } catch (Exception ignored) {}
                }
            } else {
                InputStream is = context.getContentResolver().openInputStream(uri);
                if (is != null) {
                    BitmapFactory.Options options = new BitmapFactory.Options();
                    options.inJustDecodeBounds = true;
                    BitmapFactory.decodeStream(is, null, options);
                    is.close();

                    options.inSampleSize = calculateInSampleSize(options, 320, 320);
                    options.inJustDecodeBounds = false;

                    is = context.getContentResolver().openInputStream(uri);
                    Bitmap sampled = BitmapFactory.decodeStream(is, null, options);
                    if (is != null) is.close();
                    return sampled;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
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
