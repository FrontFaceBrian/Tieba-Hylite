package com.huanchengfly.tieba.post.utils;

import android.util.Log;

/**
 * Phase 673: single log exit for caught exceptions.
 * Replaces scattered printStackTrace() calls (which go to
 * stderr and are invisible in logcat filters) and empty
 * catches on key paths. Behaviour is unchanged: callers
 * still swallow/recover exactly as before, the failure is
 * just visible now.
 */
public final class AppLog {
    private AppLog() {
    }

    public static void e(String tag, Throwable throwable) {
        if (throwable != null) {
            Log.e(tag, throwable.getMessage(), throwable);
        }
    }

    public static void e(String tag, String message, Throwable throwable) {
        Log.e(tag, message, throwable);
    }

    public static void w(String tag, String message, Throwable throwable) {
        Log.w(tag, message, throwable);
    }
}
