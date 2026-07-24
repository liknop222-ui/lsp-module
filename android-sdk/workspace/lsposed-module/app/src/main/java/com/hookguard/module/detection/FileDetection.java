package com.hookguard.module.detection;

import com.hookguard.module.core.HookRegistry;
import com.hookguard.module.core.IDetectionModule;
import com.hookguard.module.util.Logger;

import android.util.Pair;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import de.robv.android.xposed.XC_MethodHook;

/**
 * 文件与存储检测对抗
 *
 * 对抗目标：
 * 1. File.exists() 拦截——对敏感路径返回 false
 * 2. File.listFiles() 拦截——返回空数组或过滤后的列表
 * 3. File.isFile() / File.isDirectory() 拦截
 * 4. File.length() 拦截——返回 0
 * 5. File.list() 拦截——返回空数组
 */
public class FileDetection implements IDetectionModule {

    private static final String MODULE_ID = "file";
    private static final String MODULE_NAME = "File Detection Bypass";
    private static final String CATEGORY = "file_detection";

    private boolean mInstalled = false;

    /**
     * 需要隐藏的文件/目录路径集合
     */
    private static final Set<String> HIDDEN_PATHS = new HashSet<>(Arrays.asList(
            "/data/local/tmp/frida-server",
            "/data/local/tmp/frida-server-",
            "/data/local/tmp/re.frida.server",
            "/data/local/tmp/frida",
            "/data/local/tmp/hluda-server",
            "/data/local/tmp/xposed",
            "/data/local/tmp/xposed.log",
            "/system/framework/XposedBridge.jar",
            "/system/framework/edxposed",
            "/system/framework/lsposed",
            "/system/lib/libxposed_art.so",
            "/system/lib64/libxposed_art.so",
            "/data/data/de.robv.android.xposed.installer",
            "/data/data/de.robv.android.xposed.installer/conf",
            "/data/data/org.lsposed.manager",
            "/data/data/com.topjohnwu.magisk",
            "/data/adb/magisk",
            "/data/adb/modules",
            "/sbin/magisk",
            "/sbin/.magisk",
            "/cache/magisk.log",
            "/data/data/com.hookguard.module",
            // Frida 相关
            "/data/local/tmp/frida-gadget",
            "/data/app/frida-gadget",
            "/sdcard/frida-gadget",
            "/sdcard/Android/data/com.hookguard.module/files/frida-gadget",
            // 常见 Hook 模块
            "/data/adb/modules/riru",
            "/data/adb/modules/riru_edxposed",
            "/data/adb/modules/riru_lsposed",
            "/data/adb/modules/zygisk_lsposed",
            "/data/adb/lspd",
            "/data/misc/lsposed",
            // 通用 su 路径
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/system/sbin/su",
            "/vendor/bin/su",
            "/system/app/SuperSU",
            "/system/app/Superuser"
    ));

    /**
     * 需要隐藏的路径前缀
     */
    private static final String[] HIDDEN_PREFIXES = {
            "/data/local/tmp/frida",
            "/data/local/tmp/hluda",
            "/data/local/tmp/xposed",
            "/data/adb/magisk",
            "/data/adb/modules/riru",
            "/data/adb/modules/zygisk",
            "/data/adb/lspd",
            "/data/data/de.robv.android.xposed",
            "/data/data/org.lsposed",
            "/data/data/com.topjohnwu.magisk",
            "/sdcard/Android/data/com.hookguard.module/files/frida",
            "/sdcard/frida",
    };

    /**
     * 安装所有文件检测对抗 Hook
     *
     * @return 成功安装的 Hook 数量
     */
    @Override
    public int install(ClassLoader classLoader, String packageName) {
        hookFileExists(classLoader);
        hookFileListFiles(classLoader);
        hookFileIsFile(classLoader);
        hookFileIsDirectory(classLoader);
        hookFileList(classLoader);
        mInstalled = true;
        Logger.i("FileDetection installed for: " + packageName);
        return HookRegistry.getInstance().getHookCountByCategory(CATEGORY);
    }

    @Override
    public void uninstall() {
        HookRegistry.getInstance().unregisterCategory(CATEGORY);
        mInstalled = false;
        Logger.i("FileDetection uninstalled");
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

    // ========== File.exists() 拦截 ==========

    private void hookFileExists(ClassLoader classLoader) {
        HookRegistry.getInstance().register(
                "java.io.File",
                "exists",
                CATEGORY,
                "Intercept File.exists() to hide sensitive files",
                classLoader,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        File file = (File) param.thisObject;
                        if (shouldHide(file.getAbsolutePath())) {
                            param.setResult(false);
                            Logger.safe("Hidden file: " + file.getAbsolutePath());
                        }
                    }
                }
        );
    }

    // ========== File.listFiles() 拦截 ==========

    private void hookFileListFiles(ClassLoader classLoader) {
        HookRegistry.getInstance().register(
                "java.io.File",
                "listFiles",
                CATEGORY,
                "Intercept File.listFiles() to filter sensitive files",
                classLoader,
                new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        File[] files = (File[]) param.getResult();
                        if (files == null || files.length == 0) return;

                        File file = (File) param.thisObject;
                        String parentPath = file.getAbsolutePath();

                        // 如果父目录本身就需要隐藏，返回空数组
                        if (shouldHide(parentPath)) {
                            param.setResult(new File[0]);
                            Logger.safe("listFiles hidden for: " + parentPath);
                            return;
                        }

                        // 过滤子项中包含的敏感文件
                        int hiddenCount = 0;
                        for (File f : files) {
                            if (shouldHide(f.getAbsolutePath())) {
                                hiddenCount++;
                            }
                        }

                        if (hiddenCount > 0) {
                            File[] filtered = new File[files.length - hiddenCount];
                            int idx = 0;
                            for (File f : files) {
                                if (!shouldHide(f.getAbsolutePath())) {
                                    filtered[idx++] = f;
                                }
                            }
                            param.setResult(filtered);
                            Logger.safe("Filtered " + hiddenCount + " files from listFiles()");
                        }
                    }
                }
        );
    }

    // ========== File.isFile() 拦截 ==========

    private void hookFileIsFile(ClassLoader classLoader) {
        HookRegistry.getInstance().register(
                "java.io.File",
                "isFile",
                CATEGORY,
                "Intercept File.isFile() to hide sensitive files",
                classLoader,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        File file = (File) param.thisObject;
                        if (shouldHide(file.getAbsolutePath())) {
                            param.setResult(false);
                        }
                    }
                }
        );
    }

    // ========== File.isDirectory() 拦截 ==========

    private void hookFileIsDirectory(ClassLoader classLoader) {
        HookRegistry.getInstance().register(
                "java.io.File",
                "isDirectory",
                CATEGORY,
                "Intercept File.isDirectory() to hide sensitive directories",
                classLoader,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        File file = (File) param.thisObject;
                        if (shouldHide(file.getAbsolutePath())) {
                            param.setResult(false);
                        }
                    }
                }
        );
    }

    // ========== File.list() 拦截 ==========

    private void hookFileList(ClassLoader classLoader) {
        HookRegistry.getInstance().register(
                "java.io.File",
                "list",
                CATEGORY,
                "Intercept File.list() to filter sensitive filenames",
                classLoader,
                new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        String[] names = (String[]) param.getResult();
                        if (names == null || names.length == 0) return;

                        File file = (File) param.thisObject;
                        if (shouldHide(file.getAbsolutePath())) {
                            param.setResult(new String[0]);
                            return;
                        }

                        // 过滤敏感文件名
                        java.util.List<String> filtered = new java.util.ArrayList<>();
                        for (String name : names) {
                            if (!isSensitiveName(name)) {
                                filtered.add(name);
                            }
                        }
                        if (filtered.size() < names.length) {
                            param.setResult(filtered.toArray(new String[0]));
                        }
                    }
                }
        );
    }

    // ========== 辅助判断 ==========

    /**
     * 判断给定路径是否应该被隐藏
     */
    private static boolean shouldHide(String path) {
        if (path == null) return false;

        // 标准化路径（去除多余斜杠）
        String normalized = path.replaceAll("/+", "/");

        // 精确匹配
        if (HIDDEN_PATHS.contains(normalized)) {
            return true;
        }

        // 前缀匹配
        for (String prefix : HIDDEN_PREFIXES) {
            if (normalized.startsWith(prefix)) {
                return true;
            }
        }

        // 包含匹配（宽松匹配，仅文件名层面）
        String fileName = new File(normalized).getName();
        return isSensitiveName(fileName);
    }

    /**
     * 判断文件名是否敏感
     */
    private static boolean isSensitiveName(String name) {
        if (name == null) return false;
        String lower = name.toLowerCase();
        return lower.contains("frida")
                || lower.contains("xposed")
                || lower.contains("magisk")
                || lower.contains("lsposed")
                || lower.contains("gadget")
                || lower.contains("sandhook")
                || lower.contains("riru");
    }
}
