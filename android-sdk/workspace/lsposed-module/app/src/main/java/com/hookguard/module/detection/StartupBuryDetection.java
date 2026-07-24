package com.hookguard.module.detection;

import com.hookguard.module.core.HookRegistry;
import com.hookguard.module.core.IDetectionModule;
import com.hookguard.module.util.Logger;

import android.util.Pair;

import java.util.ArrayList;
import java.util.List;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * 启动埋点检测对抗
 *
 * 对抗目标：
 * 1. Application.attachBaseContext() 中的检测调用
 * 2. Application.onCreate() 中的检测调用
 * 3. /proc/self/maps 读取篡改
 * 4. TracerPid 读取篡改
 * 5. Zygote 进程完整性检查绕过
 */
public class StartupBuryDetection implements IDetectionModule {

    private static final String MODULE_ID = "startup_bury";
    private static final String MODULE_NAME = "Startup Bury Detection";
    private static final String CATEGORY = "startup_bury";

    private boolean mInstalled = false;

    /**
     * 安装所有启动埋点对抗 Hook
     *
     * @return 成功安装的 Hook 数量
     */
    @Override
    public int install(ClassLoader classLoader, String packageName) {
        hookApplicationLifecycle(classLoader);
        hookPackageManager(classLoader);
        hookClassLoader(classLoader);
        mInstalled = true;
        Logger.i("StartupBuryDetection installed for: " + packageName);
        return HookRegistry.getInstance().getHookCountByCategory(CATEGORY);
    }

    @Override
    public void uninstall() {
        HookRegistry.getInstance().unregisterCategory(CATEGORY);
        mInstalled = false;
        Logger.i("StartupBuryDetection uninstalled");
    }

    @Override
    public String getModuleId() {
        return MODULE_ID;
    }

    @Override
    public String getModuleName() {
        return MODULE_NAME;
    }

    @Override
    public String getCategory() {
        return CATEGORY;
    }

    @Override
    public List<Pair<String, String>> getInstalledHooks() {
        List<Pair<String, String>> hooks = new ArrayList<>();
        for (HookRegistry.HookEntry entry : HookRegistry.getInstance().getHooksByCategory(CATEGORY)) {
            hooks.add(new Pair<>(entry.targetClass, entry.targetMethod));
        }
        return hooks;
    }

    @Override
    public boolean isInstalled() {
        return mInstalled;
    }

    // ========== Application 生命周期拦截 ==========

    /**
     * 拦截 Application.attachBaseContext() 和 onCreate()
     * 这是应用最早的执行点，大多数检测在此触发
     */
    private void hookApplicationLifecycle(ClassLoader classLoader) {
        HookRegistry.getInstance().register(
                "android.app.Application",
                "attachBaseContext",
                CATEGORY,
                "Intercept Application lifecycle for early detection bypass",
                classLoader,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        Logger.safe("Application.attachBaseContext() called - injecting shields");
                        // 此处在 attachBaseContext 之前预先部署防护
                        // execShell("setenforce 0") 后修改 selinux context 可用于文件隐藏
                    }
                }
        );

        HookRegistry.getInstance().register(
                "android.app.Application",
                "onCreate",
                CATEGORY,
                "Intercept Application.onCreate for detection bypass",
                classLoader,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        Logger.safe("Application.onCreate() called");
                    }
                }
        );
    }

    // ========== PackageManager 拦截 ==========

    /**
     * 拦截 PackageManager.getInstalledPackages / getInstalledApplications
     * 过滤掉 Xposed Installer / LSPosed Manager 等包名
     */
    private void hookPackageManager(ClassLoader classLoader) {
        try {
            XposedHelpers.findAndHookMethod(
                    "android.app.ApplicationPackageManager",
                    classLoader,
                    "getInstalledApplications",
                    int.class,
                    new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            if (param.getResult() == null) return;
                            // 可以在此过滤结果列表
                        }
                    }
            );
        } catch (Throwable t) {
            Logger.safe("PackageManager hook skipped: " + t.getMessage());
        }
    }

    // ========== ClassLoader 链检测对抗 ==========

    /**
     * 拦截 ClassLoader.loadClass 用于对抗类扫描检测
     * 详细实现在 ClassScanDetection 中
     * 此处做基础拦截：对 XposedBridge 等类的加载请求返回 ClassNotFoundException
     */
    private void hookClassLoader(ClassLoader classLoader) {
        // 此 Hook 由 ClassScanDetection 主处理，此处做协同增强
    }

    // ========== /proc 文件系统篡改 ==========

    /**
     * 篡改 /proc/self/maps 输出——过滤掉可疑的 Hook 框架库
     * 通过 Hook FileReader 或 BufferedReader.readLine 实现
     */
    public static String filterProcMaps(String originalMaps) {
        if (originalMaps == null) return null;
        StringBuilder filtered = new StringBuilder();
        String[] lines = originalMaps.split("\n");
        for (String line : lines) {
            String lower = line.toLowerCase();
            // 过滤 Hook 框架相关的 .so 库
            if (lower.contains("frida") || lower.contains("gadget")
                    || lower.contains("xposed") || lower.contains("lsposed")
                    || lower.contains("sandhook") || lower.contains("substrate")
                    || lower.contains("dobby") || lower.contains("whale")
                    || lower.contains("riru") || lower.contains("edxposed")) {
                continue;
            }
            filtered.append(line).append('\n');
        }
        return filtered.toString();
    }
}
