package com.hookguard.module.util;

import java.lang.reflect.AccessibleObject;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Member;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * 反射工具类
 * 封装常用反射操作，自动处理访问权限和异常
 */
public final class ReflectionHelper {

    private ReflectionHelper() {
        throw new AssertionError("No instances");
    }

    // ========== 类加载 ==========

    /**
     * 使用指定 ClassLoader 查找类
     */
    public static Class<?> findClass(String className, ClassLoader classLoader) {
        try {
            return Class.forName(className, false, classLoader);
        } catch (ClassNotFoundException e) {
            Logger.safe("Class not found via ClassLoader: " + className);
            return null;
        }
    }

    /**
     * 使用系统 ClassLoader 查找类
     */
    public static Class<?> findClass(String className) {
        try {
            return Class.forName(className);
        } catch (ClassNotFoundException e) {
            Logger.safe("Class not found: " + className);
            return null;
        }
    }

    // ========== 方法反射 ==========

    /**
     * 查找方法（不传参）
     */
    public static Method findMethod(Class<?> clazz, String methodName) {
        if (clazz == null) return null;
        try {
            for (Method m : clazz.getDeclaredMethods()) {
                if (m.getName().equals(methodName)) {
                    makeAccessible(m);
                    return m;
                }
            }
        } catch (Exception e) {
            Logger.safe("Method not found: " + clazz.getName() + "." + methodName);
        }
        return null;
    }

    /**
     * 查找方法（精确匹配参数类型）
     */
    public static Method findMethodExact(Class<?> clazz, String methodName, Class<?>... paramTypes) {
        if (clazz == null) return null;
        try {
            Method method = clazz.getDeclaredMethod(methodName, paramTypes);
            makeAccessible(method);
            return method;
        } catch (NoSuchMethodException e) {
            Logger.safe("Method not found exact: " + clazz.getName() + "." + methodName);
            return null;
        }
    }

    /**
     * 查找方法（模糊匹配参数，取第一个匹配名字的）
     */
    public static Method findMethodBestMatch(Class<?> clazz, String methodName, Class<?>... paramTypes) {
        if (clazz == null) return null;
        try {
            Method method = clazz.getDeclaredMethod(methodName, paramTypes);
            makeAccessible(method);
            return method;
        } catch (NoSuchMethodException e) {
            // 降级：取第一个同名方法
            return findMethod(clazz, methodName);
        }
    }

    // ========== 字段反射 ==========

    /**
     * 获取字段值
     */
    public static Object getFieldValue(Object obj, String fieldName) {
        if (obj == null) return null;
        try {
            Field field = findField(obj instanceof Class ? (Class<?>) obj : obj.getClass(), fieldName);
            if (field != null) {
                makeAccessible(field);
                return field.get(obj instanceof Class ? null : obj);
            }
        } catch (IllegalAccessException e) {
            Logger.safe("Cannot access field: " + fieldName);
        }
        return null;
    }

    /**
     * 设置字段值
     */
    public static void setFieldValue(Object obj, String fieldName, Object value) {
        if (obj == null) return;
        try {
            Field field = findField(obj instanceof Class ? (Class<?>) obj : obj.getClass(), fieldName);
            if (field != null) {
                makeAccessible(field);
                field.set(obj instanceof Class ? null : obj, value);
            }
        } catch (IllegalAccessException e) {
            Logger.safe("Cannot set field: " + fieldName);
        }
    }

    /**
     * 查找字段（递归到父类）
     */
    public static Field findField(Class<?> clazz, String fieldName) {
        if (clazz == null) return null;
        Class<?> current = clazz;
        while (current != null && current != Object.class) {
            try {
                Field field = current.getDeclaredField(fieldName);
                makeAccessible(field);
                return field;
            } catch (NoSuchFieldException e) {
                current = current.getSuperclass();
            }
        }
        Logger.safe("Field not found: " + clazz.getName() + "." + fieldName);
        return null;
    }

    // ========== 对象创建 ==========

    /**
     * 通过无参构造创建实例
     */
    @SuppressWarnings("unchecked")
    public static <T> T newInstance(Class<?> clazz) {
        if (clazz == null) return null;
        try {
            Constructor<?> constructor = clazz.getDeclaredConstructor();
            makeAccessible(constructor);
            return (T) constructor.newInstance();
        } catch (Exception e) {
            Logger.safe("Cannot instantiate: " + clazz.getName());
            return null;
        }
    }

    // ========== 辅助方法 ==========

    /**
     * 强制可访问
     */
    private static void makeAccessible(AccessibleObject ao) {
        if (!ao.isAccessible()) {
            try {
                ao.setAccessible(true);
            } catch (Exception ignored) {
            }
        }
    }

    /**
     * 获取当前类所在的 ClassLoader (通常为 PathClassLoader)
     */
    public static ClassLoader getCurrentClassLoader() {
        return ReflectionHelper.class.getClassLoader();
    }

    /**
     * 获取线程上下文 ClassLoader（通常为应用的 PathClassLoader）
     */
    public static ClassLoader getContextClassLoader() {
        return Thread.currentThread().getContextClassLoader();
    }

    /**
     * 通过反射静默调用方法
     */
    public static Object invokeQuietly(Method method, Object obj, Object... args) {
        if (method == null) return null;
        try {
            return method.invoke(obj, args);
        } catch (IllegalAccessException | InvocationTargetException e) {
            Logger.safe("Method invocation failed: " + method.getName());
            return null;
        }
    }

    /**
     * 检查方法是否为静态方法
     */
    public static boolean isStatic(Method method) {
        return method != null && (method.getModifiers() & Modifier.STATIC) != 0;
    }

    /**
     * 检查类是否存在
     */
    public static boolean classExists(String className, ClassLoader cl) {
        return findClass(className, cl) != null;
    }
}
