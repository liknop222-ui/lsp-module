package com.hookguard.module;

import android.app.Application;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.hookguard.module.core.HookRegistry;
import com.hookguard.module.util.Logger;

import java.lang.reflect.Method;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * 主动调用通道
 *
 * 在目标应用的 Application 初始化后注入，
 * 提供以下能力：
 * 1. 通过反射调用目标应用的任意方法
 * 2. 动态启用/禁用反检测模块
 * 3. 运行时查询 Hook 状态
 * 4. 执行自定义脚本
 *
 * 通信方式：通过 Binder / ContentProvider / Broadcast / 文件共享内存
 * 默认使用反射直接调用（稳定性最高）
 */
public final class ActiveCallChannel {

    private static final ExecutorService sExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "HookGuard-ActiveCall");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    });

    private static Context sAppContext;
    private static ClassLoader sClassLoader;
    private static String sPackageName;

    private ActiveCallChannel() {
        throw new AssertionError("No instances");
    }

    /**
     * 在目标应用 Application.onCreate() 之后注入
     */
    public static void inject(Object application, XC_LoadPackage.LoadPackageParam lpparam) {
        if (application instanceof Context) {
            sAppContext = (Context) application;
        }
        sClassLoader = lpparam.classLoader;
        sPackageName = lpparam.packageName;

        Logger.i("Active call channel injected for: " + sPackageName);
    }

    // ========== 主动调用 API ==========

    /**
     * 调用目标应用中的静态方法
     *
     * @param className 完整类名
     * @param methodName 方法名
     * @param args 参数列表
     * @return 方法返回值
     */
    public static Object invokeStatic(String className, String methodName, Object... args) {
        return invokeInternal(className, methodName, null, true, args);
    }

    /**
     * 调用目标应用中的实例方法
     *
     * @param className 完整类名
     * @param methodName 方法名
     * @param instance 实例对象（null 则尝试创建新实例）
     * @param args 参数列表
     * @return 方法返回值
     */
    public static Object invokeInstance(String className, String methodName,
                                        Object instance, Object... args) {
        if (instance == null) {
            try {
                Class<?> clazz = Class.forName(className, false, sClassLoader);
                instance = clazz.newInstance();
            } catch (Exception e) {
                Logger.e("Failed to create instance: " + className, e);
                return null;
            }
        }
        return invokeInternal(className, methodName, instance, false, args);
    }

    /**
     * 在主线程执行回调
     */
    public static void runOnMainThread(Runnable runnable) {
        new Handler(Looper.getMainLooper()).post(runnable);
    }

    /**
     * 在后台线程异步执行任务
     */
    public static void runAsync(Runnable runnable) {
        sExecutor.execute(runnable);
    }

    /**
     * 动态禁用指定分类的反检测
     */
    public static void disableCategory(String category) {
        int removed = HookRegistry.getInstance().unregisterCategory(category);
        Logger.i("Category disabled: " + category + " (" + removed + " hooks removed)");
    }

    /**
     * 获取当前 Hook 统计信息
     */
    public static String getHookStats() {
        return HookRegistry.getInstance().dumpStats();
    }

    /**
     * 获取目标应用的 Context
     */
    public static Context getAppContext() {
        return sAppContext;
    }

    /**
     * 获取目标应用的 ClassLoader
     */
    public static ClassLoader getAppClassLoader() {
        return sClassLoader;
    }

    /**
     * 获取当前 Hook 的包名
     */
    public static String getPackageName() {
        return sPackageName;
    }

    // ========== 内部实现 ==========

    private static Object invokeInternal(String className, String methodName,
                                         Object instance, boolean isStatic, Object... args) {
        if (sClassLoader == null) {
            Logger.e("ClassLoader not available, channel not injected");
            return null;
        }

        try {
            Class<?> clazz = Class.forName(className, false, sClassLoader);
            Class<?>[] paramTypes = new Class<?>[args.length];
            for (int i = 0; i < args.length; i++) {
                if (args[i] != null) {
                    paramTypes[i] = args[i].getClass();
                } else {
                    paramTypes[i] = Object.class;
                }
            }

            Method method = clazz.getDeclaredMethod(methodName, paramTypes);
            method.setAccessible(true);

            Object result;
            if (isStatic) {
                result = method.invoke(null, args);
            } else {
                result = method.invoke(instance, args);
            }

            Logger.safe("Invoke success: " + className + "." + methodName);
            return result;

        } catch (NoSuchMethodException e) {
            Logger.e("Method not found: " + className + "." + methodName, e);
            return null;
        } catch (Exception e) {
            Logger.e("Invoke failed: " + className + "." + methodName, e);
            return null;
        }
    }
}
