package com.hookguard.module;

import com.hookguard.module.core.AntiDetection;
import com.hookguard.module.core.EnvironmentDetector;
import com.hookguard.module.core.HookRegistry;
import com.hookguard.module.util.Logger;
import com.hookguard.module.util.ProcessHelper;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.IXposedHookZygoteInit;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * HookGuard 主入口类
 *
 * 设计原则：
 * 1. 提前植入 -- Zygote 阶段预抢目标类，防止应用先加载导致Hook失败
 * 2. 稳定性优先 -- 所有Hook包裹try-catch，单点失败不影响全局
 * 3. 兼容性保证 -- 自动检测运行环境（真机/模拟器/虚拟机/分身空间）
 * 4. 主动调用 -- Binder通信接口支持外部主动调用
 * 5. 环境自适应 -- 根据环境类型动态调整Hook策略
 */
public class MainHook implements IXposedHookLoadPackage, IXposedHookZygoteInit {

    private static final String MODULE_PACKAGE = "com.hookguard.module";
    private static EnvironmentDetector.EnvType sEnvType = null;

    /**
     * Zygote 初始化回调 -- 最早执行时机
     * 在此阶段预加载全局Hook，确保在所有应用之前抢占目标类
     */
    @Override
    public void initZygote(StartupParam startupParam) {
        try {
            Logger.i("=== HookGuard Zygote Init Start ===");
            Logger.i("Module path: " + startupParam.modulePath);

            // 检测运行环境
            sEnvType = EnvironmentDetector.detect();
            Logger.i("Environment: " + sEnvType
                    + ", Compatibility: " + EnvironmentDetector.getCompatibilityLevel() + "/10");

            // 提前安装全局级Hook（在所有应用进程启动前生效）
            installPreemptiveHooks();

            Logger.i("=== HookGuard Zygote Init Complete ===");

        } catch (Throwable t) {
            Logger.e("Zygote init failed", t);
        }
    }

    /**
     * 应用包加载回调
     */
    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        // 跳过模块自身
        if (lpparam.packageName.equals(MODULE_PACKAGE)) {
            Logger.safe("Skip self: " + lpparam.packageName);
            return;
        }

        // 跳过系统关键进程
        if (isSystemProcess(lpparam.packageName)) {
            Logger.safe("Skip system: " + lpparam.packageName);
            return;
        }

        // 记录被Hook的包
        HookRegistry.getInstance().addHookedPackage(lpparam.packageName);

        Logger.i("Processing: " + lpparam.packageName
                + " (" + lpparam.processName + ") [env=" + sEnvType + "]");

        try {
            // 核心反检测
            installAntiDetection(lpparam);

            // 主动调用通道
            installActiveCallChannel(lpparam);

            Logger.i("Installed for: " + lpparam.packageName
                    + " | Hooks: " + HookRegistry.getInstance().getActiveHookCount());

        } catch (Throwable t) {
            Logger.e("Failed for: " + lpparam.packageName, t);
        }
    }

    // ========== 预占领级 Hook (Zygote阶段) ==========

    /**
     * 在所有应用进程启动前预先安装全局Hook
     *
     * 目的：在目标类被应用加载之前就完成Hook，
     * 防止应用先加载类导致Hook时机错失。
     * 这对分身空间和模拟器环境尤其重要。
     */
    private void installPreemptiveHooks() {
        // Hook 1: SystemProperties.get (全局设备属性拦截)
        safeHookClass(
                "android.os.SystemProperties", null,
                "get", "system_props_preemptive", "全局属性预占领",
                String.class, String.class
        );

        // Hook 2: Runtime.exec (防止通过命令检测环境)
        safeHookClass(
                "java.lang.Runtime", null,
                "exec", "runtime_exec_preemptive", "Runtime.exec预占领",
                String.class
        );

        // Hook 3: ProcessBuilder.start (防止进程检测)
        safeHookClass(
                "java.lang.ProcessBuilder", null,
                "start", "process_start_preemptive", "ProcessBuilder预占领"
        );
    }

    /**
     * 安全Hook辅助方法 - 类不存在时静默跳过
     */
    private void safeHookClass(String className, ClassLoader cl,
                               String methodName, String hookKey, String desc,
                               Object... paramTypes) {
        try {
            if (paramTypes.length == 0) {
                XposedHelpers.findAndHookMethod(className, cl, methodName,
                        new XC_MethodHook() {
                            @Override
                            protected void beforeHookedMethod(MethodHookParam param) {
                                // 预占领Hook，由具体检测模块处理
                            }
                        });
            } else {
                XposedHelpers.findAndHookMethod(className, cl, methodName, paramTypes,
                        new XC_MethodHook() {
                            @Override
                            protected void beforeHookedMethod(MethodHookParam param) {
                                // 预占领Hook
                            }
                        });
            }
            HookRegistry.getInstance().register(className, methodName, hookKey, desc, cl, null);
            Logger.safe("Preemptive: " + desc + " [" + className + "." + methodName + "]");
        } catch (NoSuchMethodError e) {
            Logger.safe("Preemptive skip (not found): " + desc);
        } catch (Throwable t) {
            Logger.w("Preemptive failed: " + desc + " - " + t.getMessage());
        }
    }

    // ========== 反检测安装 ==========

    private void installAntiDetection(XC_LoadPackage.LoadPackageParam lpparam) {
        AntiDetection.initialize(lpparam.classLoader, lpparam.packageName);
    }

    // ========== 主动调用通道 ==========

    private void installActiveCallChannel(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!EnvironmentDetector.isClassAvailable("android.app.Application", lpparam.classLoader)) {
            Logger.safe("Application class not available, skip active call channel");
            return;
        }

        HookRegistry.getInstance().register(
                "android.app.Application",
                "onCreate",
                "active_call",
                "主动调用通道注入",
                lpparam.classLoader,
                new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        try {
                            Logger.safe("Application.onCreate() for: " + lpparam.packageName);
                            ActiveCallChannel.inject(param.thisObject, lpparam);
                        } catch (Throwable t) {
                            Logger.w("Active call channel injection failed", t);
                        }
                    }
                }
        );
    }

    // ========== 辅助方法 ==========

    private boolean isSystemProcess(String packageName) {
        return packageName.equals("android")
                || packageName.startsWith("com.android.")
                || packageName.startsWith("com.google.android.")
                || packageName.equals("system")
                || packageName.startsWith("com.android.server.");
    }
}
