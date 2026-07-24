# HookGuard ProGuard Rules

# 保留 Xposed/LSPosed 入口类（不能被混淆）
-keep class com.hookguard.module.MainHook { *; }
-keep class com.hookguard.module.ActiveCallChannel { *; }

# 保留 Xposed API 接口
-keep class de.robv.android.xposed.** { *; }

# 保留反射调用的类
-keep class com.hookguard.module.core.** { *; }
-keep class com.hookguard.module.detection.** { *; }
-keep class com.hookguard.module.util.** { *; }

# 保留 Native 方法
-keepclasseswithmembernames class * {
    native <methods>;
}

# 移除日志输出（release 构建）
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}

# 保留 Annotation
-keepattributes *Annotation*

# 通用保留规则
-keepattributes Signature
-keepattributes Exceptions
-keepattributes InnerClasses
-keepattributes EnclosingMethod

# 不混淆枚举
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
