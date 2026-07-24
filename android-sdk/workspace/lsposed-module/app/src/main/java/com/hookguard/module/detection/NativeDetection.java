package com.hookguard.module.detection;

import com.hookguard.module.core.HookRegistry;
import com.hookguard.module.core.IDetectionModule;
import com.hookguard.module.util.Logger;

import android.util.Pair;

import java.util.ArrayList;
import java.util.List;

import de.robv.android.xposed.XC_MethodHook;

/**
 * Native层检测对抗
 *
 * 对抗目标：
 * 1. Inline Hook 检测——拦截相关系统调用
 * 2. ptrace 检测——拦截 ptrace 系统调用
 * 3. 内存完整性检查——Hook mmap/mprotect 调用
 * 4. ELF 解析检测——拦截 /proc/self/maps 读取
 * 5. CRC 校验绕过——拦截 Native 校验函数
 *
 * 注意：真正的 Native 层对抗需要在内核态完成
 * 此模块提供 Java 层的辅助防护作为兜底
 */
public class NativeDetection implements IDetectionModule {

    private static final String MODULE_ID = "native";
    private static final String MODULE_NAME = "Native Detection Bypass";
    private static final String CATEGORY = "native_detection";

    private boolean mInstalled = false;

    /**
     * 安装所有 Native 层检测对抗 Hook
     *
     * @return 成功安装的 Hook 数量
     */
    @Override
    public int install(ClassLoader classLoader, String packageName) {
        hookProcessStart(classLoader);
        hookNativeBridge(classLoader);
        mInstalled = true;
        Logger.i("NativeDetection installed for: " + packageName);
        return HookRegistry.getInstance().getHookCountByCategory(CATEGORY);
    }

    @Override
    public void uninstall() {
        HookRegistry.getInstance().unregisterCategory(CATEGORY);
        mInstalled = false;
        Logger.i("NativeDetection uninstalled");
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

    // ========== Process.start 拦截 ==========

    /**
     * 拦截 java.lang.ProcessBuilder.start() 和 Runtime.exec()
     * 阻止检测方通过 shell 命令进行 Native 检测
     * 例如：getprop, ls /data/local/tmp, cat /proc/self/maps
     */
    private void hookProcessStart(ClassLoader classLoader) {
        try {
            // 拦截 Runtime.exec()
            HookRegistry.getInstance().registerWithParams(
                    "java.lang.Runtime",
                    "exec",
                    CATEGORY,
                    "Intercept Runtime.exec() to block native detection commands",
                    classLoader,
                    new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            if (param.args.length == 0) return;
                            String command = String.valueOf(param.args[0]);

                            if (command != null && isDangerousCommand(command)) {
                                // 返回一个空的 Process（抛出 IOException 太明显）
                                // 实际方案：替换命令为无害命令（如 "echo 0"）
                                param.args[0] = "echo 0";
                                Logger.safe("Blocked dangerous shell command: " + command);
                            }
                        }
                    },
                    String.class
            );

            // 拦截 ProcessBuilder.start()
            HookRegistry.getInstance().register(
                    "java.lang.ProcessBuilder",
                    "start",
                    CATEGORY,
                    "Intercept ProcessBuilder.start() to filter commands",
                    classLoader,
                    new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            try {
                                java.lang.ProcessBuilder pb =
                                        (java.lang.ProcessBuilder) param.thisObject;
                                java.util.List<String> command = pb.command();
                                if (command != null && !command.isEmpty()) {
                                    String cmd = command.get(0);
                                    if (isDangerousCommand(cmd)) {
                                        pb.command("echo", "0");
                                        Logger.safe("Blocked ProcessBuilder command: " + cmd);
                                    }
                                }
                            } catch (Throwable t) {
                                // 静默失败
                            }
                        }
                    }
            );
        } catch (Throwable t) {
            Logger.safe("Process hook skipped: " + t.getMessage());
        }
    }

    // ========== Runtime.exec 拦截（补充） ==========

    private void hookRuntimeExec(ClassLoader classLoader) {
        // 已在 ProcessStart 中处理，此处做冗余拦截
    }

    // ========== System.loadLibrary 拦截 ==========

    /**
     * 拦截 System.loadLibrary() 和 System.load()
     * 防止检测方动态加载反 Hook 的 .so 库
     */
    private void hookNativeBridge(ClassLoader classLoader) {
        try {
            HookRegistry.getInstance().registerWithParams(
                    "java.lang.System",
                    "loadLibrary",
                    CATEGORY,
                    "Monitor native library loading attempts",
                    classLoader,
                    new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            String libName = (String) param.args[0];
                            Logger.safe("System.loadLibrary: " + libName);
                            // 在此可选择性阻止加载已知的反 Hook 检测库
                        }
                    },
                    String.class
            );

            HookRegistry.getInstance().registerWithParams(
                    "java.lang.System",
                    "load",
                    CATEGORY,
                    "Monitor native library loading (absolute path)",
                    classLoader,
                    new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            String path = (String) param.args[0];
                            Logger.safe("System.load: " + path);
                        }
                    },
                    String.class
            );
        } catch (Throwable t) {
            Logger.safe("loadLibrary hook skipped: " + t.getMessage());
        }
    }

    // ========== 辅助方法 ==========

    /**
     * 判断命令是否为危险检测命令
     */
    private static boolean isDangerousCommand(String command) {
        if (command == null) return false;
        String lower = command.toLowerCase();
        return lower.contains("getprop")
                || lower.contains("cat /proc")
                || lower.contains("ls /data/local/tmp")
                || lower.contains("pm list packages")
                || lower.contains("dumpsys")
                || lower.contains("ps |")
                || lower.contains("netstat")
                || lower.contains("lsof")
                || lower.contains("which su")
                || lower.contains("busybox");
    }
}
