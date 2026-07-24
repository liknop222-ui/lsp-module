package com.hookguard.module.core;

import com.hookguard.module.detection.StartupBuryDetection;
import com.hookguard.module.detection.ClassScanDetection;
import com.hookguard.module.detection.DeviceFingerprint;
import com.hookguard.module.detection.DebugDetection;
import com.hookguard.module.detection.FileDetection;
import com.hookguard.module.detection.NativeDetection;
import com.hookguard.module.detection.DynamicStringDetection;
import com.hookguard.module.detection.EnvironmentDetection;
import com.hookguard.module.util.Logger;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 反检测核心协调器
 *
 * 职责：
 * - 按优先级顺序加载 8 个反检测模块
 * - 模块级错误隔离：单个模块失败不影响其他模块安装
 * - 运行时模块开关：支持动态启用/禁用指定模块
 * - 状态追踪：记录每个模块的安装状态和耗时
 */
public final class AntiDetection {

    // 模块注册表（保持插入顺序）
    private static final Map<String, IDetectionModule> sModules = new LinkedHashMap<>();
    // 模块安装状态
    private static final Map<String, ModuleStatus> sModuleStatus = new LinkedHashMap<>();
    // 全局初始化标记
    private static volatile boolean sInitialized = false;
    // 当前作用包名
    private static volatile String sCurrentPackage = null;

    // 模块优先级常量
    public static final int PRIORITY_STARTUP = 1;
    public static final int PRIORITY_CLASS_SCAN = 2;
    public static final int PRIORITY_DYNAMIC_STRING = 3;
    public static final int PRIORITY_DEVICE_FINGERPRINT = 4;
    public static final int PRIORITY_DEBUG = 5;
    public static final int PRIORITY_FILE = 6;
    public static final int PRIORITY_NATIVE = 7;
    public static final int PRIORITY_ENVIRONMENT = 8;

    /**
     * 模块安装状态
     */
    public enum ModuleStatus {
        PENDING,    // 等待安装
        INSTALLING, // 安装中
        INSTALLED,  // 安装成功
        FAILED,     // 安装失败
        DISABLED    // 已被禁用
    }

    private AntiDetection() {
        throw new AssertionError("No instances");
    }

    /**
     * 初始化所有反检测模块
     *
     * @param classLoader 目标应用的 ClassLoader
     * @param packageName 目标应用包名
     */
    public static void initialize(ClassLoader classLoader, String packageName) {
        if (sInitialized) {
            Logger.safe("AntiDetection already initialized for: " + sCurrentPackage);
            return;
        }

        sCurrentPackage = packageName;
        Logger.i("=== AntiDetection Initializing for: " + packageName + " ===");

        long startTime = System.currentTimeMillis();

        // 注册所有模块（安装顺序即优先级顺序）
        registerAndInstall(classLoader, packageName,
                new StartupBuryDetection(),   "startup_bury",       PRIORITY_STARTUP);
        registerAndInstall(classLoader, packageName,
                new ClassScanDetection(),     "class_scan",         PRIORITY_CLASS_SCAN);
        registerAndInstall(classLoader, packageName,
                new DynamicStringDetection(),  "dynamic_string",    PRIORITY_DYNAMIC_STRING);
        registerAndInstall(classLoader, packageName,
                new DeviceFingerprint(),       "device_fingerprint", PRIORITY_DEVICE_FINGERPRINT);
        registerAndInstall(classLoader, packageName,
                new DebugDetection(),          "debug",              PRIORITY_DEBUG);
        registerAndInstall(classLoader, packageName,
                new FileDetection(),           "file",               PRIORITY_FILE);
        registerAndInstall(classLoader, packageName,
                new NativeDetection(),         "native",             PRIORITY_NATIVE);
        registerAndInstall(classLoader, packageName,
                new EnvironmentDetection(),    "environment",        PRIORITY_ENVIRONMENT);

        sInitialized = true;

        long elapsed = System.currentTimeMillis() - startTime;

        // 输出安装摘要
        Logger.i("=== AntiDetection Summary for " + packageName + " ===");
        Logger.i("Total time: " + elapsed + "ms");
        Logger.i(getStatusReport());
        Logger.i(HookRegistry.getInstance().dumpStats());
    }

    /**
     * 注册并安装单个模块（带错误隔离）
     */
    private static void registerAndInstall(ClassLoader classLoader, String packageName,
                                           IDetectionModule module, String moduleKey, int priority) {
        sModules.put(moduleKey, module);
        sModuleStatus.put(moduleKey, ModuleStatus.INSTALLING);

        try {
            int hookCount = module.install(classLoader, packageName);
            sModuleStatus.put(moduleKey, ModuleStatus.INSTALLED);
            Logger.i("[" + priority + "/8] " + module.getModuleName()
                    + " installed (" + hookCount + " hooks)");
        } catch (Throwable t) {
            sModuleStatus.put(moduleKey, ModuleStatus.FAILED);
            Logger.e("[" + priority + "/8] " + module.getModuleName()
                    + " FAILED: " + t.getMessage(), t);
        }
    }

    /**
     * 运行时禁用指定模块
     *
     * @param moduleKey 模块标识（如 "class_scan", "file" 等）
     */
    public static boolean disableModule(String moduleKey) {
        IDetectionModule module = sModules.get(moduleKey);
        if (module == null) {
            Logger.w("Module not found: " + moduleKey);
            return false;
        }

        ModuleStatus status = sModuleStatus.get(moduleKey);
        if (status == ModuleStatus.INSTALLED) {
            try {
                module.uninstall();
                sModuleStatus.put(moduleKey, ModuleStatus.DISABLED);
                Logger.i("Module disabled: " + module.getModuleName());
                return true;
            } catch (Throwable t) {
                Logger.e("Failed to disable module: " + moduleKey, t);
                return false;
            }
        }
        return false;
    }

    /**
     * 运行时重新启用指定模块
     *
     * @param moduleKey 模块标识
     * @param classLoader 目标 ClassLoader
     * @return 是否成功启用
     */
    public static boolean enableModule(String moduleKey, ClassLoader classLoader) {
        IDetectionModule module = sModules.get(moduleKey);
        if (module == null) {
            Logger.w("Module not found: " + moduleKey);
            return false;
        }

        ModuleStatus status = sModuleStatus.get(moduleKey);
        if (status == ModuleStatus.DISABLED || status == ModuleStatus.FAILED) {
            try {
                int count = module.install(classLoader, sCurrentPackage);
                sModuleStatus.put(moduleKey, ModuleStatus.INSTALLED);
                Logger.i("Module enabled: " + module.getModuleName() + " (" + count + " hooks)");
                return true;
            } catch (Throwable t) {
                sModuleStatus.put(moduleKey, ModuleStatus.FAILED);
                Logger.e("Failed to enable module: " + moduleKey, t);
                return false;
            }
        }
        return false;
    }

    /**
     * 获取指定模块的状态
     */
    public static ModuleStatus getModuleStatus(String moduleKey) {
        return sModuleStatus.getOrDefault(moduleKey, ModuleStatus.PENDING);
    }

    /**
     * 获取所有模块的状态报告
     */
    public static String getStatusReport() {
        StringBuilder sb = new StringBuilder("Module Status Report:\n");
        for (Map.Entry<String, ModuleStatus> entry : sModuleStatus.entrySet()) {
            IDetectionModule module = sModules.get(entry.getKey());
            String name = module != null ? module.getModuleName() : entry.getKey();
            sb.append("  [").append(statusIcon(entry.getValue())).append("] ")
              .append(name).append(": ").append(entry.getValue()).append("\n");
        }
        return sb.toString();
    }

    /**
     * 获取所有已成功安装的模块列表
     */
    public static List<IDetectionModule> getInstalledModules() {
        List<IDetectionModule> installed = new ArrayList<>();
        for (Map.Entry<String, ModuleStatus> entry : sModuleStatus.entrySet()) {
            if (entry.getValue() == ModuleStatus.INSTALLED) {
                IDetectionModule m = sModules.get(entry.getKey());
                if (m != null) installed.add(m);
            }
        }
        return installed;
    }

    /**
     * 卸载所有模块并重置状态
     */
    public static void reset() {
        for (Map.Entry<String, IDetectionModule> entry : sModules.entrySet()) {
            try {
                entry.getValue().uninstall();
            } catch (Throwable t) {
                Logger.w("Error uninstalling: " + entry.getKey(), t);
            }
        }
        sModules.clear();
        sModuleStatus.clear();
        sInitialized = false;
        sCurrentPackage = null;
        Logger.i("AntiDetection fully reset");
    }

    public static boolean isInitialized() {
        return sInitialized;
    }

    public static String getCurrentPackage() {
        return sCurrentPackage;
    }

    private static String statusIcon(ModuleStatus status) {
        switch (status) {
            case INSTALLED:  return "OK";
            case FAILED:     return "XX";
            case DISABLED:   return "--";
            case PENDING:    return "..";
            case INSTALLING: return ">>";
            default:         return "??";
        }
    }
}
