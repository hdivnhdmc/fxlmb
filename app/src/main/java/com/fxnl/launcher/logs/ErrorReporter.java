package com.fxnl.launcher.logs;

public class ErrorReporter {
    public enum Category {
        NETWORK,
        STORAGE,
        AUTH,
        RUNTIME,
        RENDERER,
        ARCHIVE,
        MODLOADER,
        CONFIG,
        GAME_CRASH
    }

    public static class LauncherError {
        public final Category category;
        public final String title;
        public final String explanation;
        public final String technicalLog;
        public final String suggestedSolution;
        public final boolean retryable;

        public LauncherError(Category category, String title, String explanation,
                             String technicalLog, String suggestedSolution, boolean retryable) {
            this.category = category;
            this.title = title;
            this.explanation = explanation;
            this.technicalLog = technicalLog;
            this.suggestedSolution = suggestedSolution;
            this.retryable = retryable;
        }
    }

    public static LauncherError fromException(Category category, String title, Throwable t, String solution, boolean retryable) {
        String msg = t != null && t.getMessage() != null ? t.getMessage() : "Unknown error";
        return new LauncherError(category, title, msg, android.util.Log.getStackTraceString(t), solution, retryable);
    }
}
