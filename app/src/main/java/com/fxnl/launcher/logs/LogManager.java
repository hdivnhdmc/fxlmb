package com.fxnl.launcher.logs;

import android.content.Context;
import com.fxnl.launcher.storage.StorageManager;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class LogManager {
    public interface LogListener {
        void onLogAdded(LogEntry entry);
    }

    public static class LogEntry {
        public final String timestamp;
        public final String level;
        public final String tag;
        public final String message;

        public LogEntry(String timestamp, String level, String tag, String message) {
            this.timestamp = timestamp;
            this.level = level;
            this.tag = tag;
            this.message = message;
        }

        public String format() {
            return "[" + timestamp + "] [" + level + "/" + tag + "]: " + message;
        }
    }

    private static final int MAX_ENTRIES = 2000;
    private static LogManager instance;
    private final List<LogEntry> entries = new ArrayList<>();
    private final List<LogListener> listeners = new ArrayList<>();
    private final SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss", Locale.US);
    private final File logFile;

    private LogManager(Context context) {
        this.logFile = new File(StorageManager.getInstance(context).getLogsDir(), "latestlog.txt");
    }

    public static synchronized LogManager getInstance(Context context) {
        if (instance == null) {
            instance = new LogManager(context.getApplicationContext());
        }
        return instance;
    }

    public void init() {
        try {
            if (logFile.getParentFile() != null) {
                logFile.getParentFile().mkdirs();
            }
            if (logFile.exists() && logFile.length() > 2 * 1024 * 1024) {
                logFile.delete();
            }
        } catch (Exception ignored) {
        }
    }

    public void i(String tag, String msg) { log("INFO", tag, msg); }
    public void w(String tag, String msg) { log("WARN", tag, msg); }
    public void e(String tag, String msg) { log("ERROR", tag, msg); }

    public void e(String tag, String msg, Throwable t) {
        log("ERROR", tag, msg + " -> " + (t != null ? t.getMessage() : "null"));
    }

    public synchronized void log(String level, String tag, String msg) {
        String ts = sdf.format(new Date());
        LogEntry entry = new LogEntry(ts, level, tag, msg);
        if (entries.size() >= MAX_ENTRIES) {
            entries.remove(0);
        }
        entries.add(entry);
        writeToFile(entry.format());
        for (LogListener l : new ArrayList<>(listeners)) {
            l.onLogAdded(entry);
        }
    }

    private void writeToFile(String line) {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(logFile, true))) {
            bw.write(line);
            bw.newLine();
        } catch (IOException ignored) {
        }
    }

    public synchronized List<LogEntry> getEntries(String levelFilter, String query) {
        List<LogEntry> out = new ArrayList<>();
        String q = query == null ? "" : query.toLowerCase(Locale.US);
        for (LogEntry e : entries) {
            if (levelFilter != null && !levelFilter.equals("ALL") && !e.level.equals(levelFilter)) {
                continue;
            }
            if (!q.isEmpty() && !e.message.toLowerCase(Locale.US).contains(q)
                    && !e.tag.toLowerCase(Locale.US).contains(q)) {
                continue;
            }
            out.add(e);
        }
        return out;
    }

    public File getLogFile() {
        return logFile;
    }

    public synchronized void addListener(LogListener listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public synchronized void removeListener(LogListener listener) {
        listeners.remove(listener);
    }
}
