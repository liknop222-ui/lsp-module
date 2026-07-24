package com.hookguard.module.core;

import android.os.Build;
import com.hookguard.module.util.Logger;

import java.io.File;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * 运行环境检测器
 *
 * 检测当前运行环境的类型，提供兼容性信息，
 * 确保模块在各种环境下稳定运行。
 *
 * 支持环境:
 * - 真机 Root (Magisk/KernelSU/APatch)
 * - 虚拟框架 (VMOS/光速虚拟机)
 * - 模拟器 (雷电/逍遥/MuMu/BlueStacks)
 * - 分身空间 (平行空间/双开助手/双开空间)
 * - 太极/应用转生
 */
public final class EnvironmentDetector {

    public enum EnvType {
        REAL_DEVICE_ROOT,   // 真机已Root
        REAL_DEVICE_NONROOT,// 真机无Root
        VIRTUAL_FRAMEWORK,  // 虚拟框架 (VMOS等)
        EMULATOR,           // 模拟器
        APP_CLONE_SPACE,    // 分身空间
        TAICHI,             // 太极
        UNKNOWN             // 未知
    }

    private static EnvType sDetectedType = null;
    private static boolean sChecked = false;

    private static final Set<String> EMULATOR_FILES = new HashSet<>(Arrays.asList(
            "/system/lib/libldlinux_64.so",
            "/system/bin/ldlinux_x86_64",
            "/dev/socket/qemud",
            "/dev/qemu_pipe"
    ));

    private static final Set<String> EMULATOR_PROPS = new HashSet<>(Arrays.asList(
            "ro.product.manufacturer", "unknown",
            "ro.product.brand", "generic",
            "ro.hardware", "goldfish",
            "ro.hardware", "ranchu"
    ));

    private static final Set<String> CLONE_PACKAGES = new HashSet<>(Arrays.asList(
            "com.lbe.parallel.intl",
            "com.excelliance.multiaccounts",
            "com.ludashi.dualspace",
            "com.bly.dkplat",
            "com.by.ldst"
    ));

    private EnvironmentDetector() {}

    /**
     * 检测当前运行环境类型
     */
    public static EnvType detect() {
        if (sChecked) return sDetectedType;

        try {
            // 1. 检查是否太极环境
            if (isTaiChi()) {
                sDetectedType = EnvType.TAICHI;
            }
            // 2. 检查是否模拟器
            else if (isEmulator()) {
                sDetectedType = EnvType.EMULATOR;
            }
            // 3. 检查是否虚拟框架
            else if (isVirtualFramework()) {
                sDetectedType = EnvType.VIRTUAL_FRAMEWORK;
            }
            // 4. 检查是否分身空间
            else if (isCloneSpace()) {
                sDetectedType = EnvType.APP_CLONE_SPACE;
            }
            // 5. 检查是否Root
            else if (isRooted()) {
                sDetectedType = EnvType.REAL_DEVICE_ROOT;
            }
            // 6. 默认
            else {
                sDetectedType = EnvType.REAL_DEVICE_NONROOT;
            }
        } catch (Throwable t) {
            Logger.w("Environment detection failed, defaulting to UNKNOWN", t);
            sDetectedType = EnvType.UNKNOWN;
        }

        sChecked = true;
        Logger.i("Environment detected: " + sDetectedType
                + " (Android " + Build.VERSION.SDK_INT
                + ", " + Build.MANUFACTURER + " " + Build.MODEL + ")");

        return sDetectedType;
    }

    /**
     * 检测是否为太极/应用转生
     */
    private static boolean isTaiChi() {
        try {
            // 太极有自己的类加载路径
            String classPath = System.getProperty("java.class.path");
            if (classPath != null && classPath.contains("taichi")) {
                return true;
            }
            // 太极会用 expatch 路径
            File taiChi = new File("/data/data/me.weishu.exp");
            if (taiChi.exists()) {
                return true;
            }
            File appReborn = new File("/data/data/com.excelliance.multiaccounts");
            return appReborn.exists();
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * 检测是否为模拟器
     */
    private static boolean isEmulator() {
        try {
            // 特征文件
            for (String path : EMULATOR_FILES) {
                if (new File(path).exists()) {
                    return true;
                }
            }
            // 特征属性
            String manufacturer = Build.MANUFACTURER.toLowerCase();
            String brand = Build.BRAND.toLowerCase();
            String hardware = Build.HARDWARE.toLowerCase();
            String model = Build.MODEL.toLowerCase();

            if (manufacturer.contains("unknown") || manufacturer.contains("generic")) return true;
            if (brand.contains("generic")) return true;
            if (hardware.contains("goldfish") || hardware.contains("ranchu")) return true;
            if (model.contains("sdk") || model.contains("emulator") || model.contains("simulator")) return true;

            // x86 CPU 通常是模拟器
            String[] abis = Build.SUPPORTED_ABIS;
            for (String abi : abis) {
                if (abi.contains("x86")) return true;
            }
        } catch (Throwable t) {
            // fall through
        }
        return false;
    }

    /**
     * 检测是否为虚拟框架
     */
    private static boolean isVirtualFramework() {
        try {
            // VMOS
            File vmos = new File("/data/data/com.vmos.pro");
            if (vmos.exists()) return true;

            // 光速虚拟机
            File gspeed = new File("/data/data/com.vphonegaga.titan");
            if (gspeed.exists()) return true;

            // 其他虚拟框架特征
            if (Build.BRAND != null && Build.BRAND.contains("virtual")) return true;
        } catch (Throwable t) {
            // fall through
        }
        return false;
    }

    /**
     * 检测是否为分身空间
     */
    private static boolean isCloneSpace() {
        try {
            String currentPkg = AntiDetection.getCurrentPackage();
            if (currentPkg != null && CLONE_PACKAGES.contains(currentPkg)) {
                return true;
            }
            // 检查分身环境特征文件
            File parallel = new File("/data/data/com.lbe.parallel.intl");
            return parallel.exists();
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * 检测是否已 Root
     */
    private static boolean isRooted() {
        String[] suPaths = {
            "/system/bin/su", "/system/xbin/su",
            "/sbin/su", "/system/sbin/su",
            "/vendor/bin/su", "/data/local/bin/su",
            "/data/local/xbin/su"
        };
        for (String path : suPaths) {
            if (new File(path).exists()) return true;
        }
        return false;
    }

    /**
     * 获取当前环境兼容性等级
     * @return 0-10, 越高越兼容
     */
    public static int getCompatibilityLevel() {
        EnvType type = detect();
        switch (type) {
            case REAL_DEVICE_ROOT:  return 10;
            case REAL_DEVICE_NONROOT: return 7;
            case VIRTUAL_FRAMEWORK: return 6;
            case EMULATOR:          return 5;
            case APP_CLONE_SPACE:   return 4;
            case TAICHI:            return 3;
            default:                return 1;
        }
    }

    /**
     * 安全 Hook 包装器
     * 在执行 Hook 之前检查目标类是否存在
     *
     * @param className 目标类名
     * @param classLoader 目标类加载器
     * @return 类是否可用
     */
    public static boolean isClassAvailable(String className, ClassLoader classLoader) {
        try {
            Class.forName(className, false, classLoader);
            return true;
        } catch (ClassNotFoundException e) {
            Logger.safe("Class not available, skipping: " + className);
            return false;
        } catch (Throwable t) {
            Logger.w("Class check failed: " + className, t);
            return false;
        }
    }
}
