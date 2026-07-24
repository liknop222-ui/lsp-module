package com.hookguard.module.detection;

import com.hookguard.module.core.HookRegistry;
import com.hookguard.module.core.IDetectionModule;
import com.hookguard.module.util.Logger;

import android.util.Pair;

import java.util.ArrayList;
import java.util.List;

import de.robv.android.xposed.XC_MethodHook;

/**
 * 动态字符串解密检测对抗
 *
 * 对抗目标：
 * 1. 拦截 String.equals / String.contains —— 当参数包含敏感路径时返回 false
 * 2. 拦截 String.startsWith / String.endsWith —— 同上
 * 3. 拦截字符串拼接返回 —— 在解密后替换敏感内容
 * 4. 拦截 java.util.regex.Pattern.matcher —— 阻断正则匹配敏感字符串
 *
 * 核心思路：
 * 无论检测方如何加密字符串，最终都需要将解密后的明文用于比对。
 * 在字符串比对这些原子操作上做拦截，是最高效的字符串检测对抗手段。
 */
public class DynamicStringDetection implements IDetectionModule {

    private static final String MODULE_ID = "dynamic_string";
    private static final String MODULE_NAME = "Dynamic String Detection";
    private static final String CATEGORY = "dynamic_string";

    private boolean mInstalled = false;

    /**
     * 需要拦截匹配的敏感字符串模式
     */
    private static final String[] SENSITIVE_PATTERNS = {
            "/data/local/tmp",
            "/data/local/tmp/frida",
            "frida-server",
            "frida-agent",
            "libgadget",
            "re.frida.server",
            "hluda-server",
            "XposedBridge",
            "XposedBridge.jar",
            "de.robv.android.xposed",
            "lsposed",
            "LSPosed",
            "SandHook",
            "edxposed",
            "frida-gadget",
            "gadget.so",
            "libfrida-gadget.so",
            "XposedInstaller",
            "xposed.installer",
            "magisk",
            "Magisk",
            "/sbin/su",
            "/system/su",
            "supersu",
            "SuperSU",
    };

    /**
     * 安装所有动态字符串检测对抗 Hook
     *
     * @return 成功安装的 Hook 数量
     */
    @Override
    public int install(ClassLoader classLoader, String packageName) {
        hookStringEquals(classLoader);
        hookStringContains(classLoader);
        hookStringStartsWith(classLoader);
        hookStringEndsWith(classLoader);
        mInstalled = true;
        Logger.i("DynamicStringDetection installed for: " + packageName);
        return HookRegistry.getInstance().getHookCountByCategory(CATEGORY);
    }

    @Override
    public void uninstall() {
        HookRegistry.getInstance().unregisterCategory(CATEGORY);
        mInstalled = false;
        Logger.i("DynamicStringDetection uninstalled");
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

    // ========== String.equals 拦截 ==========

    private void hookStringEquals(ClassLoader classLoader) {
        HookRegistry.getInstance().registerWithParams(
                "java.lang.String",
                "equals",
                CATEGORY,
                "Intercept String.equals to block sensitive string matching",
                classLoader,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        if (param.args.length == 0) return;
                        String thisStr = (String) param.thisObject;
                        String otherStr = String.valueOf(param.args[0]);

                        if (isSensitive(thisStr) || isSensitive(otherStr)) {
                            // 返回 false 表示不匹配
                            param.setResult(false);
                            Logger.safe("Blocked String.equals with sensitive string: "
                                    + (isSensitive(thisStr) ? thisStr : otherStr));
                        }
                    }
                },
                Object.class
        );
    }

    // ========== String.contains 拦截 ==========

    private void hookStringContains(ClassLoader classLoader) {
        HookRegistry.getInstance().registerWithParams(
                "java.lang.String",
                "contains",
                CATEGORY,
                "Intercept String.contains to block sensitive substring detection",
                classLoader,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        if (param.args.length == 0) return;
                        String haystack = (String) param.thisObject;
                        String needle = String.valueOf(param.args[0]);

                        // 如果 needle 是敏感字符串，直接返回 false
                        if (isSensitive(needle)) {
                            param.setResult(false);
                            Logger.safe("Blocked String.contains with sensitive needle: " + needle);
                            return;
                        }
                        // 如果 haystack 包含明显的敏感路径且 needle 也匹配其中的片段，
                        // 这种情况较少，通过 String.equals 和 startsWith 已可覆盖
                    }
                },
                CharSequence.class
        );
    }

    // ========== String.startsWith 拦截 ==========

    private void hookStringStartsWith(ClassLoader classLoader) {
        HookRegistry.getInstance().registerWithParams(
                "java.lang.String",
                "startsWith",
                CATEGORY,
                "Intercept String.startsWith to block path prefix detection",
                classLoader,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        if (param.args.length == 0) return;
                        String prefix = String.valueOf(param.args[0]);
                        if (isSensitive(prefix)) {
                            param.setResult(false);
                            Logger.safe("Blocked String.startsWith with: " + prefix);
                        }
                    }
                },
                String.class
        );
    }

    // ========== String.endsWith 拦截 ==========

    private void hookStringEndsWith(ClassLoader classLoader) {
        HookRegistry.getInstance().registerWithParams(
                "java.lang.String",
                "endsWith",
                CATEGORY,
                "Intercept String.endsWith to block file extension detection",
                classLoader,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        if (param.args.length == 0) return;
                        String suffix = String.valueOf(param.args[0]);
                        if (isSensitive(suffix)) {
                            param.setResult(false);
                            Logger.safe("Blocked String.endsWith with: " + suffix);
                        }
                    }
                },
                String.class
        );
    }

    // ========== 敏感字符串判断 ==========

    /**
     * 判断字符串是否包含已知敏感模式
     */
    private static boolean isSensitive(String str) {
        if (str == null) return false;
        String lower = str.toLowerCase();
        for (String pattern : SENSITIVE_PATTERNS) {
            if (lower.contains(pattern.toLowerCase())) {
                return true;
            }
        }
        return false;
    }
}
