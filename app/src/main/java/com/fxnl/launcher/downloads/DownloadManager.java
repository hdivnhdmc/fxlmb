package com.fxnl.launcher.downloads;

import android.content.Context;
import com.fxnl.launcher.logs.LogManager;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class DownloadManager {
    public interface TaskListener {
        void onTaskUpdated(DownloadTask task);
    }

    private static DownloadManager instance;
    private final OkHttpClient client;
    private final ExecutorService executor;
    private final List<DownloadTask> tasks = new CopyOnWriteArrayList<>();
    private final List<TaskListener> listeners = new CopyOnWriteArrayList<>();
    private final LogManager log;

    private DownloadManager(Context context) {
        this.log = LogManager.getInstance(context);
        this.client = new OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(45, TimeUnit.SECONDS)
                .followRedirects(true)
                .build();
        this.executor = Executors.newFixedThreadPool(3);
    }

    public static synchronized DownloadManager getInstance(Context context) {
        if (instance == null) {
            instance = new DownloadManager(context.getApplicationContext());
        }
        return instance;
    }

    public OkHttpClient getHttpClient() {
        return client;
    }

    public void enqueue(DownloadTask task) {
        tasks.add(0, task);
        notifyListeners(task);
        executor.submit(() -> executeDownload(task));
    }

    public boolean downloadBlocking(DownloadTask task) {
        if (!tasks.contains(task)) {
            tasks.add(0, task);
        }
        return executeDownload(task);
    }

    public void cancel(DownloadTask task) {
        task.cancelRequested = true;
        task.status = DownloadTask.Status.CANCELLED;
        notifyListeners(task);
    }

    public void pause(DownloadTask task) {
        task.pauseRequested = true;
        task.status = DownloadTask.Status.PAUSED;
        notifyListeners(task);
    }

    public void retry(DownloadTask task) {
        task.cancelRequested = false;
        task.pauseRequested = false;
        task.errorMessage = null;
        task.status = DownloadTask.Status.QUEUED;
        notifyListeners(task);
        executor.submit(() -> executeDownload(task));
    }

    private boolean executeDownload(DownloadTask task) {
        task.status = DownloadTask.Status.DOWNLOADING;
        notifyListeners(task);

        File partFile = new File(task.destination.getParentFile(), task.destination.getName() + ".part");
        if (partFile.getParentFile() != null) {
            partFile.getParentFile().mkdirs();
        }

        if (task.destination.exists() && verifyChecksums(task.destination, task.expectedSha1, task.expectedSha256)) {
            task.downloadedBytes = task.destination.length();
            task.totalBytes = task.destination.length();
            task.status = DownloadTask.Status.COMPLETED;
            notifyListeners(task);
            return true;
        }

        long existingBytes = partFile.exists() ? partFile.length() : 0L;
        Request.Builder reqBuilder = new Request.Builder().url(task.url);
        if (existingBytes > 0) {
            reqBuilder.addHeader("Range", "bytes=" + existingBytes + "-");
        }

        try (Response response = client.newCall(reqBuilder.build()).execute()) {
            if (!response.isSuccessful() && response.code() != 206) {
                throw new IOException("HTTP " + response.code() + " for " + task.url);
            }
            ResponseBody body = response.body();
            if (body == null) {
                throw new IOException("Empty response body");
            }

            boolean isResume = response.code() == 206;
            if (!isResume) {
                existingBytes = 0L;
                if (partFile.exists()) partFile.delete();
            }

            long contentLen = body.contentLength();
            task.totalBytes = contentLen > 0 ? existingBytes + contentLen : -1L;
            task.downloadedBytes = existingBytes;

            try (InputStream in = body.byteStream();
                 RandomAccessFile raf = new RandomAccessFile(partFile, "rw")) {
                raf.seek(existingBytes);
                byte[] buffer = new byte[16384];
                int read;
                long windowBytes = 0L;
                long windowStart = System.currentTimeMillis();

                while ((read = in.read(buffer)) != -1) {
                    if (task.cancelRequested) {
                        partFile.delete();
                        task.status = DownloadTask.Status.CANCELLED;
                        notifyListeners(task);
                        return false;
                    }
                    if (task.pauseRequested) {
                        task.status = DownloadTask.Status.PAUSED;
                        notifyListeners(task);
                        return false;
                    }
                    raf.write(buffer, 0, read);
                    task.downloadedBytes += read;
                    windowBytes += read;

                    long now = System.currentTimeMillis();
                    if (now - windowStart >= 400) {
                        task.speedBytesPerSec = (windowBytes * 1000L) / Math.max(1L, now - windowStart);
                        windowBytes = 0L;
                        windowStart = now;
                        notifyListeners(task);
                    }
                }
            }

            task.status = DownloadTask.Status.VERIFYING;
            notifyListeners(task);

            if (!verifyChecksums(partFile, task.expectedSha1, task.expectedSha256)) {
                partFile.delete();
                throw new IOException("Checksum verification failed");
            }

            if (task.destination.exists()) {
                task.destination.delete();
            }
            if (!partFile.renameTo(task.destination)) {
                throw new IOException("Failed to finalize downloaded file");
            }

            task.status = DownloadTask.Status.COMPLETED;
            task.speedBytesPerSec = 0L;
            notifyListeners(task);
            return true;

        } catch (Exception e) {
            log.e("DownloadManager", "Failed: " + task.title, e);
            task.errorMessage = e.getMessage();
            task.status = DownloadTask.Status.FAILED;
            task.speedBytesPerSec = 0L;
            notifyListeners(task);
            return false;
        }
    }

    public static boolean verifyChecksums(File file, String sha1, String sha256) {
        if (!file.exists()) return false;
        try {
            if (sha1 != null && !sha1.isEmpty()) {
                if (!sha1.equalsIgnoreCase(computeHash(file, "SHA-1"))) return false;
            }
            if (sha256 != null && !sha256.isEmpty()) {
                if (!sha256.equalsIgnoreCase(computeHash(file, "SHA-256"))) return false;
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static String computeHash(File file, String algo) throws Exception {
        MessageDigest digest = MessageDigest.getInstance(algo);
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] buf = new byte[16384];
            int n;
            while ((n = fis.read(buf)) > 0) {
                digest.update(buf, 0, n);
            }
        }
        byte[] hash = digest.digest();
        StringBuilder sb = new StringBuilder();
        for (byte b : hash) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    public List<DownloadTask> getTasks() {
        return new ArrayList<>(tasks);
    }

    public void addListener(TaskListener listener) {
        if (!listeners.contains(listener)) listeners.add(listener);
    }

    public void removeListener(TaskListener listener) {
        listeners.remove(listener);
    }

    private void notifyListeners(DownloadTask task) {
        for (TaskListener l : listeners) {
            l.onTaskUpdated(task);
        }
    }
}
