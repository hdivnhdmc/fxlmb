package com.fxnl.launcher.downloads;

import java.io.File;

public class DownloadTask {
    public enum Status {
        QUEUED, DOWNLOADING, PAUSED, VERIFYING, COMPLETED, FAILED, CANCELLED
    }

    public final String id;
    public final String title;
    public final String url;
    public final File destination;
    public final String expectedSha1;
    public final String expectedSha256;

    public volatile Status status = Status.QUEUED;
    public volatile long downloadedBytes = 0L;
    public volatile long totalBytes = -1L;
    public volatile long speedBytesPerSec = 0L;
    public volatile String errorMessage = null;
    public volatile boolean cancelRequested = false;
    public volatile boolean pauseRequested = false;

    public DownloadTask(String id, String title, String url, File destination,
                        String expectedSha1, String expectedSha256) {
        this.id = id;
        this.title = title;
        this.url = url;
        this.destination = destination;
        this.expectedSha1 = expectedSha1;
        this.expectedSha256 = expectedSha256;
    }

    public int getProgressPercent() {
        if (totalBytes <= 0) return 0;
        return (int) Math.min(100, (downloadedBytes * 100L) / totalBytes);
    }
}
