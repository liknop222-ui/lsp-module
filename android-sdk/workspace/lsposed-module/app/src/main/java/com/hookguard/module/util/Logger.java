package com.hookguard.module.util;

import android.util.Log;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 日志工具类
 * 统一管理模块日志输出，支持分级和格式化
 */
public final class Logger {

    private static final String TAG = "HookGuard";
    private static final String TAG_PREFIX = "[HG] ";

    // 日志级别
    public enum Level {
        VERBOSE(0),
        DEBUG(1),
        INFO(2),
        WARN(3),
        ERROR(4);

        final int value;

        Level(int value) {
            this.value = value;
        }
    }

    private static Level sMinLevel = Level.DEBUG;

    private Logger() {
        throw new AssertionError("No instances");
    }

    // ========== 公共API ==========

    public static void setMinLevel(Level level) {
        sMinLevel = level;
    }

    public static void v(String msg) {
        log(Level.VERBOSE, msg, null);
    }

    public static void d(String msg) {
        log(Level.DEBUG, msg, null);
    }

    public static void i(String msg) {
        log(Level.INFO, msg, null);
    }

    public static void w(String msg) {
        log(Level.WARN, msg, null);
    }

    public static void w(String msg, Throwable tr) {
        log(Level.WARN, msg, tr);
    }

    public static void e(String msg) {
        log(Level.ERROR, msg, null);
    }

    public static void e(String msg, Throwable tr) {
        log(Level.ERROR, msg, tr);
    }

    // ========== 内部实现 ==========

    private static void log(Level level, String msg, Throwable tr) {
        if (level.value < sMinLevel.value) {
            return;
        }

        String fullMsg = TAG_PREFIX + msg;
        if (tr != null) {
            fullMsg += "\n" + getStackTraceString(tr);
        }

        switch (level) {
            case VERBOSE:
                Log.v(TAG, fullMsg);
                break;
            case DEBUG:
                Log.d(TAG, fullMsg);
                break;
            case INFO:
                Log.i(TAG, fullMsg);
                break;
            case WARN:
                Log.w(TAG, fullMsg);
                break;
            case ERROR:
                Log.e(TAG, fullMsg);
                break;
        }
    }

    private static String getStackTraceString(Throwable tr) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        tr.printStackTrace(pw);
        pw.flush();
        return sw.toString();
    }

    /**
     * 安全日志：仅在 debug 模式下输出，避免日志泄露检测特征
     */
    public static void safe(String msg) {
        if (sMinLevel.value <= Level.DEBUG.value) {
            Log.d(TAG, TAG_PREFIX + msg);
        }
    }
}
