package com.hookguard.module.detection;

import com.hookguard.module.core.HookRegistry;
import com.hookguard.module.core.IDetectionModule;
import com.hookguard.module.util.Logger;

import android.util.Pair;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import de.robv.android.xposed.XC_MethodHook;

/**
 * Java层类扫描检测对抗
 *
 * 对抗目标：
 * 1. ClassLoader.loadClass() 拦截——对已知框架类返回 ClassNotFoundException
 * 2. Class.forName() 拦截——同上
 * 3. ClassLoader 链清理——移除异常的 ClassLoader
 * 4. 已加载类集合清理——从 ClassLoader.classes 集合中移除框架类
 */
public class ClassScanDetection implements IDetectionModule {

    private static final String MODULE_ID = "class_scan";
    private static final String MODULE_NAME = "Class Scan Detection";
    private static final String CATEGORY = "class_scan";

    private boolean mInstalled = false;

    /**
     * 需要拦截的框架类名集合
     */
    private static final Set<String> BLOCKED_CLASSES = new HashSet<>(Arrays.asList(
            "de.robv.android.xposed.XposedBridge",
            "de.robv.android.xposed.XposedHelpers",
            "de.robv.android.xposed.XC_MethodHook",
            "de.robv.android.xposed.IXposedHookLoadPackage",
            "de.robv.android.xposed.callbacks.XC_LoadPackage",
            "org.lsposed.lspd.LSPosed",
            "com.swift.sandhook.SandHook",
            "me.weishu.exp.Exposed",
            "com.topjohnwu.magisk.Magisk",
            "de.robv.android.xposed.XposedInit",
            "de.robv.android.xposed.XposedBridge$1",
            "dalvik.system.DexClassLoader",
            // 新增常见类名
            "com.example.xposed.Xposed",
            "de.robv.android.xposed.installer.XposedApp",
            "org.lsposed.lspd.core.Main",
            "com.elderdrivers.riru.common.RiruHelper"
    ));

    /**
     * 安装所有类扫描检测对抗 Hook
     *
     * @return 成功安装的 Hook 数量
     */
    @Override
    public int install(ClassLoader classLoader, String packageName) {
        hookClassLoaderLoadClass(classLoader);
        hookClassForName(classLoader);
        mInstalled = true;
        Logger.i("ClassScanDetection installed for: " + packageName);
        return HookRegistry.getInstance().getHookCountByCategory(CATEGORY);
    }

    @Override
    public void uninstall() {
        HookRegistry.getInstance().unregisterCategory(CATEGORY);
        mInstalled = false;
        Logger.i("ClassScanDetection uninstalled");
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

    // ========== ClassLoader.loadClass 拦截 ==========

    /**
     * 拦截 java.lang.ClassLoader.loadClass(String)
     * 这是最核心的类扫描对抗 Hook
     *
     * 策略：
     * - 检测到的框架类名直接抛出 ClassNotFoundException（伪造未加载状态）
     * - 注意不要误拦截正常类
     */
    private void hookClassLoaderLoadClass(ClassLoader classLoader) {
        HookRegistry.getInstance().registerWithParams(
                "java.lang.ClassLoader",
                "loadClass",
                CATEGORY,
                "Intercept ClassLoader.loadClass to hide framework classes",
                classLoader,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        if (param.args.length == 0) return;
                        String className = (String) param.args[0];

                        // 检查是否为需要拦截的框架类
                        if (className != null && CLASS_ACCESS_GRANTED) {
                            for (String blocked : BLOCKED_CLASSES) {
                                if (className.equals(blocked) || className.startsWith(blocked + "$")) {
                                    // 抛出 ClassNotFoundException 伪装类不存在
                                    param.setThrowable(new ClassNotFoundException(
                                            "Class not found: " + className));
                                    Logger.safe("Blocked class load attempt: " + className);
                                    return;
                                }
                            }
                        }
                    }
                },
                String.class
        );
    }

    // ========== Class.forName 拦截 ==========

    /**
     * 拦截 java.lang.Class.forName(String, boolean, ClassLoader)
     */
    private void hookClassForName(ClassLoader classLoader) {
        HookRegistry.getInstance().registerWithParams(
                "java.lang.Class",
                "forName",
                CATEGORY,
                "Intercept Class.forName to hide framework classes",
                classLoader,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        if (param.args.length == 0) return;
                        String className = (String) param.args[0];

                        if (className != null) {
                            for (String blocked : BLOCKED_CLASSES) {
                                if (className.equals(blocked) || className.startsWith(blocked + "$")) {
                                    param.setThrowable(new ClassNotFoundException(
                                            "Class not found: " + className));
                                    Logger.safe("Blocked Class.forName: " + className);
                                    return;
                                }
                            }
                        }
                    }
                },
                String.class, boolean.class, ClassLoader.class
        );
    }

    // ========== 辅助 ==========

    /**
     * 是否可以正常访问类（切换标志）
     * 模块内部的类加载请求不应被拦截
     */
    private static volatile boolean CLASS_ACCESS_GRANTED = true;

    public static void grantClassAccess(boolean granted) {
        CLASS_ACCESS_GRANTED = granted;
    }
}
