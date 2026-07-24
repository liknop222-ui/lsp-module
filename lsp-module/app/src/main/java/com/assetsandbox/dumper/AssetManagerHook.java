package com.assetsandbox.dumper;

import java.lang.reflect.Method;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

/**
 * AssetManager 系统级 Hook
 *
 * 在 APP 的 AssetGuard hook 之前/之后拦截 AssetManager.open/list
 * 实现:
 * 1. open(String) / open(String, int) → 捕获路径 + Tee InputStream
 * 2. list(String) → 合并已知路径 (绕过防dump)
 * 3. openFd(String) → 捕获路径
 * 4. openNonAsset → 捕获路径
 */
public class AssetManagerHook {

    private static final String TAG = "AssetSandbox";

    /**
     * 安装所有 AssetManager hooks
     */
    public static void hook(ClassLoader classLoader,
                            final PathCollector pathCollector,
                            final StreamInterceptor streamInterceptor) {
        Class<?> amClass;
        try {
            amClass = XposedHelpers.findClass(
                "android.content.res.AssetManager", classLoader);
        } catch (Throwable e) {
            MainHook.log("[AM] AssetManager 类未找到: " + e.getMessage());
            return;
        }

        // --- 1. Hook open(String) ---
        try {
            XposedHelpers.findAndHookMethod(amClass, "open",
                String.class, new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                        String path = (String) param.args[0];
                        pathCollector.recordPath(path);

                        // Tee 返回的 InputStream
                        java.io.InputStream is = (java.io.InputStream) param.getResult();
                        if (is != null) {
                            byte[] data = streamInterceptor.readAll(is);
                            if (data != null && data.length > 0) {
                                streamInterceptor.saveBytes(data, path);
                                // 替换为新的 InputStream
                                param.setResult(new java.io.ByteArrayInputStream(data));
                            }
                        }
                    }
                });
            MainHook.log("[AM] open(String) 已hook");
        } catch (Throwable e) {
            MainHook.log("[AM] open(String) hook失败: " + e.getMessage());
        }

        // --- 2. Hook open(String, int) ---
        try {
            XposedHelpers.findAndHookMethod(amClass, "open",
                String.class, int.class, new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                        String path = (String) param.args[0];
                        pathCollector.recordPath(path);

                        java.io.InputStream is = (java.io.InputStream) param.getResult();
                        if (is != null) {
                            byte[] data = streamInterceptor.readAll(is);
                            if (data != null && data.length > 0) {
                                streamInterceptor.saveBytes(data, path);
                                param.setResult(new java.io.ByteArrayInputStream(data));
                            }
                        }
                    }
                });
            MainHook.log("[AM] open(String,int) 已hook");
        } catch (Throwable e) {
            MainHook.log("[AM] open(String,int) hook失败: " + e.getMessage());
        }

        // --- 3. Hook list(String) - 增强返回 ---
        try {
            XposedHelpers.findAndHookMethod(amClass, "list",
                String.class, new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                        String dir = (String) param.args[0];
                        String[] original = (String[]) param.getResult();

                        // 合并已知路径
                        String[] known = pathCollector.getPathsUnder(dir);
                        if (known.length > 0) {
                            String[] merged = mergeArrays(original, known);
                            param.setResult(merged);
                        }
                    }
                });
            MainHook.log("[AM] list(String) 已hook");
        } catch (Throwable e) {
            MainHook.log("[AM] list(String) hook失败: " + e.getMessage());
        }

        // --- 4. Hook openFd(String) ---
        try {
            XposedHelpers.findAndHookMethod(amClass, "openFd",
                String.class, new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                        String path = (String) param.args[0];
                        pathCollector.recordPath(path);
                    }
                });
            MainHook.log("[AM] openFd(String) 已hook");
        } catch (Throwable e) {}

        // --- 5. Hook openNonAsset ---
        try {
            XposedHelpers.findAndHookMethod(amClass, "openNonAsset",
                String.class, new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                        String path = (String) param.args[0];
                        pathCollector.recordPath(path);

                        java.io.InputStream is = (java.io.InputStream) param.getResult();
                        if (is != null) {
                            byte[] data = streamInterceptor.readAll(is);
                            if (data != null && data.length > 0) {
                                streamInterceptor.saveBytes(data, path);
                                param.setResult(new java.io.ByteArrayInputStream(data));
                            }
                        }
                    }
                });
            MainHook.log("[AM] openNonAsset(String) 已hook");
        } catch (Throwable e) {}

        // --- 6. 枚举并 hook 所有 AssetManager 子类 ---
        try {
            // 某些保护方案会创建 AssetManager 子类
            for (Method m : amClass.getDeclaredMethods()) {
                String mName = m.getName();
                // 跳过已hook的方法
                if (mName.equals("open") || mName.equals("list") ||
                    mName.equals("openFd") || mName.equals("openNonAsset")) continue;

                // hook 返回 InputStream 的方法
                if (java.io.InputStream.class.isAssignableFrom(m.getReturnType()) &&
                    m.getParameterTypes().length >= 1 &&
                    m.getParameterTypes()[0] == String.class) {
                    try {
                        XposedBridge.hookMethod(m, new XC_MethodHook() {
                            @Override
                            protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                                String path = null;
                                for (Object arg : param.args) {
                                    if (arg instanceof String) {
                                        path = (String) arg;
                                        break;
                                    }
                                }
                                if (path != null) {
                                    pathCollector.recordPath(path);
                                    java.io.InputStream is = (java.io.InputStream) param.getResult();
                                    if (is != null) {
                                        byte[] data = streamInterceptor.readAll(is);
                                        if (data != null && data.length > 0) {
                                            streamInterceptor.saveBytes(data, path);
                                            param.setResult(new java.io.ByteArrayInputStream(data));
                                        }
                                    }
                                }
                            }
                        });
                    } catch (Throwable ignored) {}
                }
            }
        } catch (Throwable e) {}
    }

    /**
     * 合并两个字符串数组, 去重
     */
    private static String[] mergeArrays(String[] a1, String[] a2) {
        java.util.Set<String> seen = new java.util.LinkedHashSet<>();
        if (a1 != null) {
            for (String s : a1) seen.add(s);
        }
        if (a2 != null) {
            for (String s : a2) if (!seen.contains(s)) seen.add(s);
        }
        return seen.toArray(new String[0]);
    }
}
