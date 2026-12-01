package com.pocketmedia.app.storage;

import android.content.Context;
import android.os.Environment;
import android.os.StatFs;

import java.io.File;

public class StorageManager {

    public static class StorageInfo {
        public long totalBytes;
        public long freeBytes;
        public long usedBytes;

        public StorageInfo(long totalBytes, long freeBytes) {
            this.totalBytes = totalBytes;
            this.freeBytes = freeBytes;
            this.usedBytes = Math.max(0, totalBytes - freeBytes);
        }
    }

    public static StorageInfo getInternalStorageInfo() {
        try {
            File path = Environment.getDataDirectory();
            StatFs stat = new StatFs(path.getPath());
            long blockSize = stat.getBlockSizeLong();
            long totalBlocks = stat.getBlockCountLong();
            long availableBlocks = stat.getAvailableBlocksLong();
            return new StorageInfo(totalBlocks * blockSize, availableBlocks * blockSize);
        } catch (Exception e) {
            return new StorageInfo(0, 0);
        }
    }

    public static StorageInfo getExternalSdCardInfo(Context context) {
        try {
            File[] externalFilesDirs = context.getExternalFilesDirs(null);
            if (externalFilesDirs != null && externalFilesDirs.length > 1) {
                File sdCardFile = externalFilesDirs[1];
                if (sdCardFile != null) {
                    StatFs stat = new StatFs(sdCardFile.getPath());
                    long blockSize = stat.getBlockSizeLong();
                    long totalBlocks = stat.getBlockCountLong();
                    long availableBlocks = stat.getAvailableBlocksLong();
                    return new StorageInfo(totalBlocks * blockSize, availableBlocks * blockSize);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return new StorageInfo(0, 0);
    }
}
