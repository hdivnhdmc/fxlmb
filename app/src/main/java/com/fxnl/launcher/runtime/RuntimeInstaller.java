package com.fxnl.launcher.runtime;

import android.content.Context;
import android.system.Os;
import com.fxnl.launcher.downloads.DownloadManager;
import com.fxnl.launcher.downloads.DownloadTask;
import com.fxnl.launcher.logs.LogManager;
import com.fxnl.launcher.storage.StorageManager;
import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class RuntimeInstaller {

    public static String resolveRuntimeUrl(Context context, int majorVersion) {
        if (majorVersion == 8) {
            return "https://github.com/PojavLauncherTeam/android-openjdk-build-multiarch/releases/download/jre8-40df388/jre8-arm64-20220811-release.tar.xz";
        } else if (majorVersion == 21) {
            return "https://nightly.link/PojavLauncherTeam/android-openjdk-build-multiarch/actions/runs/8216398145/jre21-aarch64.zip";
        }
        return "https://github.com/PojavLauncherTeam/android-openjdk-build-multiarch/releases/download/jre17-ec28559/jre17-arm64-20210825-release.tar.xz";
    }

    public static boolean installRuntime(Context context, int majorVersion, File localArchive) throws IOException {
        StorageManager storage = StorageManager.getInstance(context);
        LogManager log = LogManager.getInstance(context);
        File targetDir = new File(storage.getRuntimesDir(), "jre" + majorVersion);
        if (targetDir.exists()) {
            StorageManager.deleteRecursively(targetDir);
        }
        targetDir.mkdirs();

        File archive = localArchive;
        if (archive == null) {
            String url = resolveRuntimeUrl(context, majorVersion);
            log.i("RuntimeInstaller", "Downloading Java " + majorVersion + " from " + url);
            String ext = url.toLowerCase(Locale.US).endsWith(".zip") ? ".zip" : ".tar.xz";
            archive = new File(storage.getTempDir(), "jre" + majorVersion + "-arm64" + ext);
            if (archive.exists()) archive.delete();
            DownloadTask task = new DownloadTask("jre-" + majorVersion, "OpenJDK " + majorVersion + " ARM64", url, archive, null, null);
            boolean ok = DownloadManager.getInstance(context).downloadBlocking(task);
            if (!ok) {
                throw new IOException("Download failed: " + task.errorMessage);
            }
        }

        if (archive.getName().toLowerCase(Locale.US).endsWith(".tar.xz")) {
            extractTarXz(archive, targetDir, log);
        } else if (archive.getName().toLowerCase(Locale.US).endsWith(".zip")) {
            extractZip(archive, targetDir);
            extractNestedTarXz(targetDir, log);
        } else {
            throw new IOException("Unsupported runtime archive: " + archive.getName());
        }

        File jli = JavaRuntime.findFileRecursive(targetDir, "libjli.so");
        File jvm = JavaRuntime.findFileRecursive(targetDir, "libjvm.so");
        log.i("RuntimeInstaller", "Java " + majorVersion + " check: jli=" + (jli != null) + " jvm=" + (jvm != null));
        if (jli == null && jvm == null) {
            throw new IOException("Extracted Java " + majorVersion + " but libjli.so/libjvm.so not found in " + targetDir.getAbsolutePath());
        }
        return true;
    }

    private static void extractNestedTarXz(File dir, LogManager log) throws IOException {
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File f : files) {
            if (f.isFile() && f.getName().toLowerCase(Locale.US).endsWith(".tar.xz")) {
                extractTarXz(f, dir, log);
                f.delete();
            } else if (f.isDirectory()) {
                extractNestedTarXz(f, log);
            }
        }
    }

    private static void extractTarXz(File archive, File destDir, LogManager log) throws IOException {
        List<String[]> pendingSymlinks = new ArrayList<>();
        int fileCount = 0;

        try (FileInputStream fis = new FileInputStream(archive);
             BufferedInputStream bis = new BufferedInputStream(fis);
             XZCompressorInputStream xzIn = new XZCompressorInputStream(bis);
             TarArchiveInputStream tarIn = new TarArchiveInputStream(xzIn)) {
            TarArchiveEntry entry;
            byte[] buf = new byte[16384];
            while ((entry = tarIn.getNextEntry()) != null) {
                File out = StorageManager.safeResolveChild(destDir, entry.getName());
                if (entry.isDirectory()) {
                    out.mkdirs();
                } else if (entry.isSymbolicLink()) {
                    pendingSymlinks.add(new String[]{entry.getLinkName(), out.getAbsolutePath()});
                } else {
                    if (out.getParentFile() != null) out.getParentFile().mkdirs();
                    try (FileOutputStream fos = new FileOutputStream(out)) {
                        int n;
                        while ((n = tarIn.read(buf)) != -1) {
                            fos.write(buf, 0, n);
                        }
                    }
                    if ((entry.getMode() & 0100) != 0) {
                        out.setExecutable(true);
                    }
                    fileCount++;
                    if (fileCount <= 5) {
                        log.i("RuntimeInstaller", "Extracted: " + entry.getName());
                    }
                }
            }
        }

        for (String[] link : pendingSymlinks) {
            File linkFile = new File(link[1]);
            if (linkFile.getParentFile() != null) linkFile.getParentFile().mkdirs();
            if (linkFile.exists()) linkFile.delete();
            try {
                Os.symlink(link[0], link[1]);
            } catch (Exception ignored) {
            }
        }
        log.i("RuntimeInstaller", "Total files extracted: " + fileCount + ", symlinks: " + pendingSymlinks.size());
    }

    private static void extractZip(File archive, File destDir) throws IOException {
        try (ZipInputStream zis = new ZipInputStream(new BufferedInputStream(new FileInputStream(archive)))) {
            ZipEntry entry;
            byte[] buf = new byte[16384];
            while ((entry = zis.getNextEntry()) != null) {
                File out = StorageManager.safeResolveChild(destDir, entry.getName());
                if (entry.isDirectory()) {
                    out.mkdirs();
                } else {
                    if (out.getParentFile() != null) out.getParentFile().mkdirs();
                    try (FileOutputStream fos = new FileOutputStream(out)) {
                        int n;
                        while ((n = zis.read(buf)) != -1) {
                            fos.write(buf, 0, n);
                        }
                    }
                }
            }
        }
    }
}
