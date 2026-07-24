package com.hookguard.module.util;

import android.os.Process;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;

/**
 * 进程与环境工具类
 * 提供进程信息读取、maps解析、TracerPid获取等功能
 */
public final class ProcessHelper {

    private ProcessHelper() {
        throw new AssertionError("No instances");
    }

    // ========== 进程信息 ==========

    /**
     * 获取当前进程 PID
     */
    public static int getPid() {
        return Process.myPid();
    }

    /**
     * 获取当前进程名（通过 /proc/self/cmdline）
     */
    public static String getProcessName() {
        try {
            BufferedReader reader = new BufferedReader(
                    new FileReader("/proc/self/cmdline"));
            String name = reader.readLine();
            reader.close();
            return name != null ? name.trim() : "";
        } catch (IOException e) {
            return "";
        }
    }

    /**
     * 读取 /proc/self/status 中指定字段的值
     */
    public static String getProcStatusField(String field) {
        try {
            BufferedReader reader = new BufferedReader(
                    new FileReader("/proc/self/status"));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith(field + ":")) {
                    reader.close();
                    return line.substring(field.length() + 1).trim();
                }
            }
            reader.close();
        } catch (IOException e) {
            Logger.safe("Failed to read /proc/self/status field: " + field);
        }
        return null;
    }

    /**
     * 读取 TracerPid 值
     */
    public static int getTracerPid() {
        String value = getProcStatusField("TracerPid");
        if (value != null) {
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException ignored) {
            }
        }
        return -1;
    }

    /**
     * 检测当前进程是否被 ptrace 附加
     */
    public static boolean isTraced() {
        return getTracerPid() > 0;
    }

    // ========== Maps 解析 ==========

    /**
     * 读取 /proc/self/maps 内容
     */
    public static String readProcMaps() {
        StringBuilder sb = new StringBuilder();
        try {
            BufferedReader reader = new BufferedReader(
                    new FileReader("/proc/self/maps"));
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
            reader.close();
        } catch (IOException e) {
            Logger.safe("Failed to read /proc/self/maps");
        }
        return sb.toString();
    }

    /**
     * 检查 maps 中是否包含指定的共享库
     */
    public static boolean hasLibrary(String libName) {
        String maps = readProcMaps();
        return maps.contains(libName);
    }

    /**
     * 检查 maps 中是否包含任一可疑库
     */
    public static boolean hasAnyLibrary(String... libNames) {
        String maps = readProcMaps();
        for (String lib : libNames) {
            if (maps.contains(lib)) {
                Logger.safe("Detected library in maps: " + lib);
                return true;
            }
        }
        return false;
    }

    // ========== 文件路径判断 ==========

    /**
     * 常见 Hook 框架相关路径列表
     */
    public static final String[] SUSPICIOUS_PATHS = {
            "/data/local/tmp/frida-server",
            "/data/local/tmp/re.frida.server",
            "/data/local/tmp/frida",
            "/data/local/tmp/xposed",
            "/data/local/tmp/hluda-server",
            "/system/framework/XposedBridge.jar",
            "/system/framework/lsposed",
            "/data/data/de.robv.android.xposed.installer",
            "/data/data/org.lsposed.manager",
            "/data/data/com.topjohnwu.magisk",
            "/sdcard/Android/data/com.hookguard.module/files/frida-gadget",
            "frida-agent",
            "libgadget.so",
            "gadget.so",
            "libfrida-gadget",
    };

    /**
     * 常见 Xposed/LSPosed 类名列表
     */
    public static final String[] SUSPICIOUS_CLASSES = {
            "de.robv.android.xposed.XposedBridge",
            "de.robv.android.xposed.XposedHelpers",
            "de.robv.android.xposed.XC_MethodHook",
            "de.robv.android.xposed.IXposedHookLoadPackage",
            "de.robv.android.xposed.callbacks.XC_LoadPackage",
            "org.lsposed.lspd.LSPosed",
            "com.swift.sandhook.SandHook",
            "me.weishu.exp.Exposed",
            "com.topjohnwu.magisk.Magisk",
    };

    /**
     * 模拟器/虚拟环境特征属性列表
     */
    public static final String[][] EMULATOR_PROPS = {
            {"ro.kernel.qemu", "1"},
            {"ro.hardware", "goldfish"},
            {"ro.hardware", "ranchu"},
            {"ro.product.cpu.abi", "x86"},
            {"ro.build.tags", "test-keys"},
            {"ro.secure", "0"},
    };
}
