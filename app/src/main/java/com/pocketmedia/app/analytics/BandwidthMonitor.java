package com.pocketmedia.app.analytics;

import java.util.concurrent.atomic.AtomicLong;

public class BandwidthMonitor {

    private static final AtomicLong totalBytesTransferred = new AtomicLong(0);
    private static final AtomicLong bytesInCurrentWindow = new AtomicLong(0);
    private static long lastWindowTimestamp = System.currentTimeMillis();
    private static volatile long currentSpeedBytesPerSec = 0;

    public static void recordTransferredBytes(long bytes) {
        if (bytes <= 0) return;
        totalBytesTransferred.addAndGet(bytes);
        bytesInCurrentWindow.addAndGet(bytes);

        long now = System.currentTimeMillis();
        long diff = now - lastWindowTimestamp;
        if (diff >= 1000) {
            synchronized (BandwidthMonitor.class) {
                if (now - lastWindowTimestamp >= 1000) {
                    long windowBytes = bytesInCurrentWindow.getAndSet(0);
                    currentSpeedBytesPerSec = (windowBytes * 1000) / (now - lastWindowTimestamp);
                    lastWindowTimestamp = now;
                }
            }
        }
    }

    public static long getTotalBytesTransferred() {
        return totalBytesTransferred.get();
    }

    public static long getCurrentSpeedBytesPerSec() {
        long now = System.currentTimeMillis();
        if (now - lastWindowTimestamp > 2000) {
            currentSpeedBytesPerSec = 0;
        }
        return currentSpeedBytesPerSec;
    }

    public static void reset() {
        totalBytesTransferred.set(0);
        bytesInCurrentWindow.set(0);
        currentSpeedBytesPerSec = 0;
        lastWindowTimestamp = System.currentTimeMillis();
    }
}
