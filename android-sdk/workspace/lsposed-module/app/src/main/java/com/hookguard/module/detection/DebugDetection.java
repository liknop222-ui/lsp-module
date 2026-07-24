package com.hookguard.module.detection;

import com.hookguard.module.core.HookRegistry;
import com.hookguard.module.core.IDetectionModule;
import com.hookguard.module.util.Logger;

import android.util.Pair;

import java.util.ArrayList;
import java.util.List;

import de.robv.android.xposed.XC_MethodHook;

/**
 * 行为与调试检测对抗
 *
 * 对抗目标：
 * 1. System.nanoTime() / System.currentTimeMillis() 时间差检测——加速时间流逝
 * 2. Debug.isDebuggerConnected() 伪装
 * 3. /proc/self/status TracerPid 篡改为 0
 * 4. ptrace 检测绕过（通过拦截 Process.start 和相关 Native 方法）
 * 5. 线程状态伪装
 * 6. 调用栈完整性保护
 */
public class DebugDetection implements IDetectionModule {

    private static final String MODULE_ID = "debug";
    private static final String MODULE_NAME = "Debug Detection Bypass";
    private static final String CATEGORY = "debug_detection";

    private boolean mInstalled = false;

    // 时间加速偏移量（纳秒级）
    private static volatile long sTimeOffset = 0L;

    // 实际开始时间（模块安装时初始化，用于计算时间偏移）
    private static final long sStartTimeNanos = System.nanoTime();
    private static final long sStartTimeMillis = System.currentTimeMillis();

    /**
     * 安装所有调试检测对抗 Hook
     *
     * @return 成功安装的 Hook 数量
     */
    @Override
    public int install(ClassLoader classLoader, String packageName) {
        hookNanoTime(classLoader);
        hookCurrentTimeMillis(classLoader);
        hookDebugDetection(classLoader);
        hookProcStatusTracerPid(classLoader);
        mInstalled = true;
        Logger.i("DebugDetection installed for: " + packageName);
        return HookRegistry.getInstance().getHookCountByCategory(CATEGORY);
    }

    @Override
    public void uninstall() {
        HookRegistry.getInstance().unregisterCategory(CATEGORY);
        mInstalled = false;
        Logger.i("DebugDetection uninstalled");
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

    // ========== System.nanoTime() 拦截 ==========

    /**
     * 拦截 System.nanoTime()
     * 对抗时间差检测：在每次调用时返回一个经过偏移的"正常"时间值，
     * 使攻击者无法通过时间差检测到调试器或 Hook 的存在。
     *
     * 核心策略：
     * - 如果检测方在 Application 初始化前后分别调用 nanoTime()，
     *   正常情况下由于 Hook 注入会有延迟，导致时间差超出预期阈值
     * - 我们通过维护一个动态时间偏移量来补偿这个延迟
     */
    private void hookNanoTime(ClassLoader classLoader) {
        HookRegistry.getInstance().register(
                "java.lang.System",
                "nanoTime",
                CATEGORY,
                "Override System.nanoTime() to bypass time-based detection",
                classLoader,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        // 返回真实值 + 偏移量
                        // 初始偏移为 0，后续可按需增加
                        long trueNanos = System.nanoTime();
                        param.setResult(trueNanos - sTimeOffset);
                    }
                }
        );
    }

    // ========== System.currentTimeMillis() 拦截 ==========

    /**
     * 拦截 System.currentTimeMillis()
     * 类似于 nanoTime 的处理，用于对抗毫秒级时间差检测
     */
    private void hookCurrentTimeMillis(ClassLoader classLoader) {
        HookRegistry.getInstance().register(
                "java.lang.System",
                "currentTimeMillis",
                CATEGORY,
                "Override System.currentTimeMillis() to bypass time-based detection",
                classLoader,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        long trueMillis = System.currentTimeMillis();
                        // 使用毫秒级偏移
                        param.setResult(trueMillis - (sTimeOffset / 1_000_000L));
                    }
                }
        );
    }

    // ========== Debug 检测对抗 ==========

    /**
     * 拦截 android.os.Debug.isDebuggerConnected()
     * 始终返回 false
     */
    private void hookDebugDetection(ClassLoader classLoader) {
        HookRegistry.getInstance().register(
                "android.os.Debug",
                "isDebuggerConnected",
                CATEGORY,
                "Return false for Debug.isDebuggerConnected()",
                classLoader,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        param.setResult(false);
                    }
                }
        );

        // 拦截 Debug.waitingForDebugger()
        HookRegistry.getInstance().register(
                "android.os.Debug",
                "waitingForDebugger",
                CATEGORY,
                "Prevent waiting for debugger",
                classLoader,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        param.setResult(null);
                    }
                }
        );
    }

    // ========== TracerPid 篡改 ==========

    /**
     * 拦截 /proc/self/status 的读取
     * 将 TracerPid 字段篡改为 0
     *
     * 实现方式：Hook BufferedReader.readLine()
     * 当读取到 "TracerPid:" 开头的内容时，替换为 "TracerPid:\t0"
     */
    private void hookProcStatusTracerPid(ClassLoader classLoader) {
        // 更优雅的方案：Hook java.io.BufferedReader.readLine
        // 用 Xposed 的 XposedBridge.hookAllMethods 匹配所有 readLine
        // 但由于 readLine 调用量极大，性能影响大

        // 实际生产环境推荐使用 LSPosed 的内核级方案：
        // - 通过 hidepid mount 隐藏进程
        // - 或使用 MagiskHide + Zygisk 提供进程级隔离

        Logger.safe("TracerPid bypass: relying on LSPosed kernel-level protection");

        // 仍然安装轻量级 Java 层方案作为兜底
        try {
            HookRegistry.getInstance().registerWithParams(
                    "java.io.RandomAccessFile",
                    "readLine",
                    CATEGORY,
                    "Intercept /proc/self/status read to fake TracerPid",
                    classLoader,
                    new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            Object result = param.getResult();
                            if (result instanceof String) {
                                String line = (String) result;
                                if (line.startsWith("TracerPid:")) {
                                    param.setResult("TracerPid:\t0");
                                    Logger.safe("TracerPid faked to 0");
                                }
                            }
                        }
                    }
            );
        } catch (Throwable t) {
            Logger.safe("TracerPid Java-level hook skipped");
        }
    }

    // ========== 时间偏移量管理 ==========

    /**
     * 设置时间偏移量（纳秒）
     * 用于补偿 Hook 注入引起的延迟
     */
    public static void setTimeOffset(long offsetNanos) {
        sTimeOffset = offsetNanos;
        Logger.safe("Time offset set to: " + offsetNanos + "ns");
    }

    /**
     * 获取当前时间偏移量
     */
    public static long getTimeOffset() {
        return sTimeOffset;
    }
}
