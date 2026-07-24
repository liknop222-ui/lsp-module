package com.assetsandbox.dumper;

import android.app.Application;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.lang.reflect.Method;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * Asset Sandbox Dumper - LSP 模块入口
 *
 * 核心理念: 沙箱包裹 + 透明捕获 + 主动枚举 + 内存Dump
 *
 * 工作流程:
 * 1. 在系统层 hook AssetManager.open/list (在APP的hook之前)
 * 2. 透明 Tee 所有经过 AssetManager 的 InputStream
 * 3. 收集所有被访问的资源路径 (不依赖 list(), 绕过防dump)
 * 4. APP加载完成后, 主动遍历所有路径强制触发解密
 * 5. 从内存中扫描并 dump 完整的 assets
 */
public class MainHook implements IXposedHookLoadPackage {

    private static final String TAG = "AssetSandbox";
    private static final String DUMP_DIR = "/storage/emulated/0/Download/dump-sandbox/";
    private static final long ACTIVE_DUMP_DELAY = 30000L; // 30秒后主动dump

    private static MainHook instance;
    private String packageName;
    private Context appContext;
    private Handler handler;
    private PathCollector pathCollector;
    private StreamInterceptor streamInterceptor;
    private MemoryDumper memoryDumper;
    private boolean dumpTriggered = false;

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) throws Throwable {
        // 跳过系统进程
        if (lpparam.packageName.startsWith("android") ||
            lpparam.packageName.startsWith("com.android") ||
            lpparam.packageName.startsWith("com.google")) {
            return;
        }

        instance = this;
        this.packageName = lpparam.packageName;
        this.pathCollector = new PathCollector();
        this.streamInterceptor = new StreamInterceptor(DUMP_DIR, pathCollector);
        this.memoryDumper = new MemoryDumper(DUMP_DIR);
        this.handler = new Handler(Looper.getMainLooper());

        log("============================================================");
        log("  Asset Sandbox Dumper - LSP 模块已加载");
        log("  目标包名: " + packageName);
        log("  Dump目录: " + DUMP_DIR);
        log("============================================================");

        // 1. Hook AssetManager (系统层, 在APP hook之前生效)
        AssetManagerHook.hook(lpparam.classLoader, pathCollector, streamInterceptor);

        // 2. Hook Application.onCreate 获取 Context
        hookApplication(lpparam);

        // 3. Hook WebView
        hookWebView(lpparam);

        // 4. Hook SO 加载 (密钥提取)
        hookNativeLoad(lpparam);
    }

    /**
     * Hook Application.onCreate 获取 Context, 并触发延迟dump
     */
    private void hookApplication(XC_LoadPackage.LoadPackageParam lpparam) {
        try {
            XposedHelpers.findAndHookMethod(
                Application.class,
                "onCreate",
                new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                        appContext = (Application) param.thisObject;
                        log("[app] Application.onCreate 完成");

                        // 延迟主动dump
                        handler.postDelayed(() -> {
                            log("[active] 延迟主动dump触发");
                            triggerActiveDump();
                        }, ACTIVE_DUMP_DELAY);

                        // 延迟内存扫描
                        handler.postDelayed(() -> {
                            log("[active] 延迟内存扫描触发");
                            memoryDumper.scanMemory();
                            streamInterceptor.flushAll();
                        }, ACTIVE_DUMP_DELAY + 5000);
                    }
                }
            );
        } catch (Throwable e) {
            log("[app] Application hook失败: " + e.getMessage());
        }
    }

    /**
     * Hook WebView 资源拦截
     */
    private void hookWebView(XC_LoadPackage.LoadPackageParam lpparam) {
        try {
            // Hook WebViewClient.shouldInterceptRequest
            Class<?> wvcClass = XposedHelpers.findClass(
                "android.webkit.WebViewClient", lpparam.classLoader);

            // 重载1: (WebView, WebResourceRequest)
            try {
                Method m1 = WebViewClient_shouldInterceptRequest_Req(wvcClass);
                if (m1 != null) {
                    XposedBridge.hookMethod(m1, new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                            try {
                                Object request = param.args[1];
                                Object url = XposedHelpers.callMethod(request, "getUrl");
                                String urlStr = url != null ? url.toString() : "";
                                if (!urlStr.isEmpty()) {
                                    pathCollector.recordPath(extractPathFromUrl(urlStr));
                                }
                                // 捕获响应
                                Object resp = param.getResult();
                                if (resp != null) {
                                    streamInterceptor.captureWebResponse(resp, urlStr);
                                }
                            } catch (Throwable ignored) {}
                        }
                    });
                }
            } catch (Throwable ignored) {}

            // 重载2: (WebView, String)
            try {
                XposedHelpers.findAndHookMethod(wvcClass,
                    "shouldInterceptRequest",
                    "android.webkit.WebView", String.class,
                    new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                            String url = (String) param.args[1];
                            if (url != null && !url.isEmpty()) {
                                pathCollector.recordPath(extractPathFromUrl(url));
                            }
                            Object resp = param.getResult();
                            if (resp != null) {
                                streamInterceptor.captureWebResponse(resp, url);
                            }
                        }
                    });
            } catch (Throwable ignored) {}

            log("[WV] WebViewClient.shouldInterceptRequest 已hook");
        } catch (Throwable e) {
            log("[WV] WebView hook失败: " + e.getMessage());
        }

        // Hook WebResourceResponse 构造函数
        try {
            Class<?> wrrClass = XposedHelpers.findClass(
                "android.webkit.WebResourceResponse", lpparam.classLoader);

            XposedHelpers.findAndHookConstructor(wrrClass,
                String.class, String.class, java.io.InputStream.class,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                        java.io.InputStream is = (java.io.InputStream) param.args[2];
                        if (is != null) {
                            byte[] data = streamInterceptor.readAll(is);
                            if (data != null && data.length > 0) {
                                String fname = "wv_" + System.currentTimeMillis() +
                                    streamInterceptor.detectExt(data);
                                streamInterceptor.saveBytes(data, fname);
                                // 替换为新的InputStream
                                param.args[2] = new java.io.ByteArrayInputStream(data);
                            }
                        }
                    }
                });
            log("[WV] WebResourceResponse 构造函数已hook");
        } catch (Throwable e) {}
    }

    private Method WebViewClient_shouldInterceptRequest_Req(Class<?> wvcClass) {
        try {
            Class<?> wrrClass = Class.forName("android.webkit.WebResourceRequest");
            return wvcClass.getDeclaredMethod("shouldInterceptRequest",
                android.webkit.WebView.class, wrrClass);
        } catch (Throwable e) {
            return null;
        }
    }

    private String extractPathFromUrl(String url) {
        String path = url;
        if (path.startsWith("file:///android_asset/")) {
            path = path.substring("file:///android_asset/".length());
        }
        if (path.startsWith("assets/")) {
            path = path.substring("assets/".length());
        }
        int qIdx = path.indexOf("?");
        if (qIdx >= 0) path = path.substring(0, qIdx);
        return path;
    }

    /**
     * Hook SO 加载, 检测 AssetGuard native库
     */
    private void hookNativeLoad(XC_LoadPackage.LoadPackageParam lpparam) {
        try {
            XposedHelpers.findAndHookMethod(System.class, "load",
                String.class, new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                        String path = (String) param.args[0];
                        if (path != null && path.contains("assetguard")) {
                            log("[native] SO加载: " + path);
                        }
                    }
                });

            XposedHelpers.findAndHookMethod(System.class, "loadLibrary",
                String.class, new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                        String name = (String) param.args[0];
                        if (name != null && name.contains("assetguard")) {
                            log("[native] 库加载: " + name);
                        }
                    }
                });
            log("[native] System.load/loadLibrary 已hook");
        } catch (Throwable e) {}
    }

    /**
     * 触发主动全量dump
     */
    public void triggerActiveDump() {
        if (dumpTriggered) return;
        dumpTriggered = true;

        log("[active] ===== 主动全量Dump开始 =====");
        log("[active] 已收集路径: " + pathCollector.getPathCount() + " 个");

        if (appContext == null) {
            log("[active] Context未就绪");
            return;
        }

        try {
            android.content.res.AssetManager am = appContext.getAssets();

            // 1. 主动打开所有已收集的路径
            int success = 0, failed = 0;
            for (String path : pathCollector.getAllPaths()) {
                if (path.endsWith("/")) continue;
                if (path.contains(".assetguard/")) continue;

                try {
                    java.io.InputStream is = am.open(path);
                    if (is != null) {
                        byte[] data = streamInterceptor.readAll(is);
                        if (data != null && data.length > 0) {
                            streamInterceptor.saveBytes(data, path);
                            success++;
                        }
                        is.close();
                    }
                } catch (Exception e) {
                    failed++;
                }
            }
            log("[active] 路径遍历: 成功=" + success + " 失败=" + failed);

            // 2. 递归枚举
            log("[active] 尝试递归枚举...");
            int[] enumResult = recursiveEnumerate(am, "", 3);
            log("[active] 递归枚举: 新增路径=" + enumResult[0] + " 新增文件=" + enumResult[1]);

            // 3. 保存路径列表和日志
            pathCollector.savePathList(DUMP_DIR);
            streamInterceptor.flushAll();

            log("[active] ===== 主动全量Dump完成 =====");
            log("[active] 总计: " + streamInterceptor.getSavedCount() + " 文件, " +
                (streamInterceptor.getSavedBytes() / 1024) + " KB");

        } catch (Throwable e) {
            log("[active] Dump异常: " + e.getMessage());
        }
    }

    /**
     * 递归枚举 assets 目录
     */
    private int[] recursiveEnumerate(android.content.res.AssetManager am, String dir, int depth) {
        int newPaths = 0, newFiles = 0;
        if (depth <= 0) return new int[]{0, 0};

        try {
            String[] list = am.list(dir);
            if (list == null) return new int[]{0, 0};

            for (String name : list) {
                String fullPath = dir.isEmpty() ? name : (dir + "/" + name);

                if (!pathCollector.hasPath(fullPath)) {
                    pathCollector.recordPath(fullPath);
                    newPaths++;
                }

                try {
                    java.io.InputStream is = am.open(fullPath);
                    if (is != null) {
                        byte[] data = streamInterceptor.readAll(is);
                        if (data != null && data.length > 0) {
                            streamInterceptor.saveBytes(data, fullPath);
                            newFiles++;
                        }
                        is.close();
                    }
                } catch (Exception e) {
                    // 可能是目录, 递归
                    int[] sub = recursiveEnumerate(am, fullPath, depth - 1);
                    newPaths += sub[0];
                    newFiles += sub[1];
                }
            }
        } catch (Exception e) {}

        return new int[]{newPaths, newFiles};
    }

    public static MainHook getInstance() {
        return instance;
    }

    public static void log(String msg) {
        Log.i(TAG, msg);
        // 同时写入文件
        if (instance != null && instance.streamInterceptor != null) {
            instance.streamInterceptor.appendLog(msg);
        }
    }

    public static void triggerDump() {
        if (instance != null) {
            instance.triggerActiveDump();
        }
    }
}
