# 保持 Xposed 入口类
-keep class com.assetsandbox.dumper.MainHook { *; }
-keep class com.assetsandbox.dumper.DumpReceiver { *; }

# 保持 Xposed 接口
-keep class de.robv.android.xposed.IXposedHookLoadPackage { *; }
-keep class de.robv.android.xposed.XC_MethodHook { *; }
-keep class de.robv.android.xposed.XposedBridge { *; }
-keep class de.robv.android.xposed.XposedHelpers { *; }
