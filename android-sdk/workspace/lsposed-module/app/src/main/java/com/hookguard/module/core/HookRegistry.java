package com.hookguard.module.core;

import com.hookguard.module.util.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

/**
 * Hook 注册管理器
 * 统一管理所有 Hook 的生命周期，支持注册、取消、查询
 * 核心设计：单例模式 + 并发安全的 Map 存储
 */
public final class HookRegistry {

    // Hook 条目描述
    public static class HookEntry {
        public final String targetClass;
        public final String targetMethod;
        public final String category;      // 分类: anti_detection, utility 等
        public final String description;   // Hook 用途描述
        public final XC_MethodHook callback;
        public volatile boolean isActive;

        HookEntry(String targetClass, String targetMethod, String category,
                  String description, XC_MethodHook callback) {
            this.targetClass = targetClass;
            this.targetMethod = targetMethod;
            this.category = category;
            this.description = description;
            this.callback = callback;
            this.isActive = false;
        }
    }

    // ========== 单例 ==========

    private static final HookRegistry INSTANCE = new HookRegistry();

    private HookRegistry() {
    }

    public static HookRegistry getInstance() {
        return INSTANCE;
    }

    // ========== 状态管理 ==========

    /** 所有注册的 Hook 条目 */
    private final Map<String, HookEntry> mHookMap = new ConcurrentHashMap<>();

    /** 模块总开关 */
    private volatile boolean mModuleEnabled = true;

    /** 已 Hook 的应用包名集合 */
    private final List<String> mHookedPackages = Collections.synchronizedList(new ArrayList<>());

    /**
     * 注册并激活一个 Hook
     *
     * @param targetClass 目标类名（全限定名）
     * @param targetMethod 目标方法名
     * @param category 分类标签
     * @param description 功能描述
     * @param classLoader 目标应用的 ClassLoader
     * @param callback Hook 回调
     * @return 是否成功注册
     */
    public boolean register(final String targetClass, final String targetMethod,
                            final String category, final String description,
                            final ClassLoader classLoader,
                            final XC_MethodHook callback) {
        return registerWithParams(targetClass, targetMethod, category, description,
                classLoader, callback, (Object[]) null);
    }

    /**
     * 注册并激活一个带参数类型匹配的 Hook
     */
    public boolean registerWithParams(final String targetClass, final String targetMethod,
                                      final String category, final String description,
                                      final ClassLoader classLoader,
                                      final XC_MethodHook callback,
                                      final Object... paramTypesOrCallback) {
        if (!mModuleEnabled) {
            Logger.safe("Module disabled, skipping hook: " + targetClass + "." + targetMethod);
            return false;
        }

        String key = targetClass + "#" + targetMethod;

        // 防重复注册
        if (mHookMap.containsKey(key)) {
            Logger.safe("Hook already registered: " + key);
            return true;
        }

        try {
            // 尝试查找目标类
            Class<?> clazz = XposedHelpers.findClassIfExists(targetClass, classLoader);
            if (clazz == null) {
                Logger.safe("Class not found (skip): " + targetClass);
                return false;
            }

            // 尝试 Hook 方法
            XC_MethodHook.Unhook unhook;
            if (paramTypesOrCallback != null && paramTypesOrCallback.length > 0) {
                // 带参数类型参数
                unhook = XposedHelpers.findAndHookMethod(
                        targetClass, classLoader, targetMethod, paramTypesOrCallback);
            } else {
                // 无参方法
                unhook = XposedHelpers.findAndHookMethod(
                        targetClass, classLoader, targetMethod, callback);
            }

            if (unhook != null) {
                HookEntry entry = new HookEntry(targetClass, targetMethod,
                        category, description, callback);
                entry.isActive = true;
                mHookMap.put(key, entry);
                Logger.i("Hook registered: " + key + " [" + category + "] " + description);
                return true;
            }
        } catch (XposedHelpers.ClassNotFoundError e) {
            Logger.safe("Class not found: " + targetClass);
        } catch (NoSuchMethodError e) {
            Logger.safe("Method not found: " + targetClass + "." + targetMethod);
        } catch (Throwable t) {
            Logger.w("Failed to register hook: " + key, t);
        }

        return false;
    }

    /**
     * 取消指定 Hook（通过 unhook 引用）
     */
    public boolean unregister(String key) {
        HookEntry entry = mHookMap.remove(key);
        if (entry != null) {
            entry.isActive = false;
            Logger.i("Hook unregistered: " + key);
            return true;
        }
        return false;
    }

    /**
     * 批量取消某个分类下的所有 Hook
     */
    public int unregisterCategory(String category) {
        int count = 0;
        List<String> toRemove = new ArrayList<>();
        for (Map.Entry<String, HookEntry> e : mHookMap.entrySet()) {
            if (e.getValue().category.equals(category)) {
                toRemove.add(e.getKey());
            }
        }
        for (String key : toRemove) {
            if (unregister(key)) count++;
        }
        Logger.i("Unregistered " + count + " hooks from category: " + category);
        return count;
    }

    // ========== 查询接口 ==========

    /**
     * 获取所有活跃 Hook 列表
     */
    public List<HookEntry> getActiveHooks() {
        List<HookEntry> active = new ArrayList<>();
        for (HookEntry entry : mHookMap.values()) {
            if (entry.isActive) {
                active.add(entry);
            }
        }
        return active;
    }

    /**
     * 按分类获取 Hook 列表
     */
    public List<HookEntry> getHooksByCategory(String category) {
        List<HookEntry> result = new ArrayList<>();
        for (HookEntry entry : mHookMap.values()) {
            if (entry.category.equals(category)) {
                result.add(entry);
            }
        }
        return result;
    }

    /**
     * 获取活跃 Hook 数量
     */
    public int getActiveHookCount() {
        int count = 0;
        for (HookEntry entry : mHookMap.values()) {
            if (entry.isActive) count++;
        }
        return count;
    }

    /**
     * 获取按分类统计的数量
     */
    public Map<String, Integer> getCategoryStats() {
        Map<String, Integer> stats = new ConcurrentHashMap<>();
        for (HookEntry entry : mHookMap.values()) {
            if (entry.isActive) {
                stats.merge(entry.category, 1, Integer::sum);
            }
        }
        return stats;
    }

    /**
     * 获取指定分类的活跃 Hook 数量
     */
    public int getHookCountByCategory(String category) {
        int count = 0;
        for (HookEntry entry : mHookMap.values()) {
            if (entry.isActive && entry.category.equals(category)) {
                count++;
            }
        }
        return count;
    }

    // ========== 模块控制 ==========

    public void setModuleEnabled(boolean enabled) {
        mModuleEnabled = enabled;
        Logger.i("Module " + (enabled ? "enabled" : "disabled"));
    }

    public boolean isModuleEnabled() {
        return mModuleEnabled;
    }

    public void addHookedPackage(String packageName) {
        if (!mHookedPackages.contains(packageName)) {
            mHookedPackages.add(packageName);
        }
    }

    public List<String> getHookedPackages() {
        return Collections.unmodifiableList(mHookedPackages);
    }

    // ========== 调试输出 ==========

    /**
     * 输出当前所有活跃 Hook 的摘要
     */
    public String dumpStats() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== HookGuard Stats ===\n");
        sb.append("Module Enabled: ").append(mModuleEnabled).append('\n');
        sb.append("Active Hooks: ").append(getActiveHookCount()).append('\n');
        sb.append("Hooked Packages: ").append(mHookedPackages.size()).append('\n');
        sb.append("--- Per Category ---\n");
        Map<String, Integer> stats = getCategoryStats();
        for (Map.Entry<String, Integer> e : stats.entrySet()) {
            sb.append("  ").append(e.getKey()).append(": ").append(e.getValue()).append('\n');
        }
        sb.append("--- Active Hooks ---\n");
        for (HookEntry entry : getActiveHooks()) {
            sb.append("  ").append(entry.targetClass).append(".")
                    .append(entry.targetMethod).append(" [").append(entry.category)
                    .append("] ").append(entry.description).append('\n');
        }
        return sb.toString();
    }
}
