# HookGuard - LSPosed Anti-Detection Module

## 项目概述

HookGuard 是一个基于 LSPosed 框架的 Android Hook 模块，提供全面的反检测能力，覆盖八大检测维度：

| 模块 | 对抗目标 |
|------|---------|
| StartupBuryDetection | 启动埋点检测、Application 生命周期检测、/proc 文件系统检测 |
| ClassScanDetection | Java 层类扫描检测、ClassLoader 链分析 |
| DynamicStringDetection | 动态字符串解密检测、敏感字符串比对 |
| DeviceFingerprint | 设备指纹检测、模拟器检测、Build 属性伪装 |
| DebugDetection | 调试检测、TracerPid 检测、时间差检测 |
| FileDetection | 文件系统检测、敏感文件隐藏 |
| NativeDetection | Native 层检测、Shell 命令执行拦截 |
| EnvironmentDetection | 环境完整性检测、端口扫描、代理检测、VPN 检测 |

## 项目结构

```
lsposed-module/
├── .gitignore                           # Git 忽略规则
├── setup.sh                             # 环境初始化脚本
├── build.gradle.kts                     # 根构建配置（统一版本管理）
├── settings.gradle.kts                  # 项目设置
├── gradle.properties                    # Gradle 全局属性
├── gradle/wrapper/
│   └── gradle-wrapper.properties        # Gradle Wrapper 版本声明
├── app/
│   ├── build.gradle.kts                 # App 构建配置（签名/ABI/Lint）
│   ├── proguard-rules.pro              # R8/ProGuard 混淆规则
│   └── src/main/
│       ├── AndroidManifest.xml          # 模块清单（Xposed 元数据）
│       ├── assets/xposed_init           # Hook 入口类声明
│       ├── res/values/arrays.xml        # LSPosed 作用域配置
│       └── java/com/hookguard/module/
│           ├── MainHook.java                    # 主入口 (IXposedHookLoadPackage + IXposedHookZygoteInit)
│           ├── ActiveCallChannel.java            # 主动调用通道（反射+线程调度）
│           └── core/
│               ├── IDetectionModule.java         # 检测模块统一接口
│               ├── AntiDetection.java            # 反检测协调器（模块级错误隔离）
│               └── HookRegistry.java             # Hook 注册管理器（生命周期+统计）
│           ├── detection/
│           │   ├── StartupBuryDetection.java     # [P1] 启动埋点 + Application 生命周期
│           │   ├── ClassScanDetection.java       # [P2] ClassLoader.loadClass + Class.forName
│           │   ├── DynamicStringDetection.java   # [P3] String.equals/contains/startsWith/endsWith
│           │   ├── DeviceFingerprint.java        # [P4] SystemProperties.get 30+ 属性伪装
│           │   ├── DebugDetection.java           # [P5] nanoTime/currentTimeMillis/Debug/TracerPid
│           │   ├── FileDetection.java            # [P6] File.exists/listFiles/isFile/isDirectory/list
│           │   ├── NativeDetection.java          # [P7] Runtime.exec/ProcessBuilder/loadLibrary
│           │   └── EnvironmentDetection.java     # [P8] Socket.connect/NetworkInterface/Settings/proxy
│           └── util/
│               ├── Logger.java                   # 日志工具（分级输出 + 安全日志）
│               ├── ReflectionHelper.java         # 反射工具（类/方法/字段/实例）
│               └── ProcessHelper.java            # 进程工具（PID/TracerPid/maps/路径列表）
```

## 构建方法

### 前提条件
- Android Studio Hedgehog (2023.1.1) 或更高版本
- Android SDK 34
- JDK 11 或更高版本

### 构建步骤

```bash
# 1. 设置 Gradle Wrapper
gradle wrapper --gradle-version 8.5

# 2. 编译 Debug 版本
./gradlew assembleDebug

# 3. 编译 Release 版本（已混淆）
./gradlew assembleRelease
```

### 输出文件

- `app/build/outputs/apk/debug/app-debug.apk`
- `app/build/outputs/apk/release/app-release.apk`

## 安装与使用

### 前置依赖
1. Magisk (推荐 v26.0+)
2. Zygisk 已启用
3. LSPosed (Zygisk 版本) 已安装
4. Shamiko 模块 (可选，用于增强隐藏)

### 安装步骤
1. 将编译好的 APK 安装到设备
2. 在 LSPosed Manager 中启用 HookGuard 模块
3. 配置作用域（选择需要 Hook 的目标应用）
4. 重启目标应用使其生效

### 验证 Hook 是否生效

```bash
# 通过 logcat 查看 Hook 日志
adb logcat -s HookGuard:V
```

## 主动调用说明

HookGuard 提供了主动调用通道 (`ActiveCallChannel`)，允许从外部动态调用目标应用内的功能：

```java
// 在目标进程内调用静态方法
ActiveCallChannel.invokeStatic("com.example.TargetClass", "targetMethod", arg1, arg2);

// 禁用指定分类的反检测
ActiveCallChannel.disableCategory("class_scan");

// 获取当前 Hook 统计
String stats = ActiveCallChannel.getHookStats();
```

## 技术架构

### 分层防御
1. **Java 层 Hook**：在应用层通过 LSPosed 拦截关键 API
2. **进程级隔离**：利用 LSPosed 的进程隔离特性隐藏 Hook 痕迹
3. **内核态兜底**：配合 MagiskHide/Shamiko/Zygisk 提供内核级保护

### 模块生命周期

所有检测模块实现统一的 `IDetectionModule` 接口：

```
IDetectionModule
├── getModuleId()        → 模块唯一标识
├── getModuleName()      → 模块名称
├── getCategory()        → 分类标签
├── install()            → 安装 Hook（返回安装数量）
├── uninstall()          → 卸载所有 Hook
├── isInstalled()        → 查询安装状态
└── getInstalledHooks()  → 获取已安装 Hook 列表
```

### AntiDetection 协调器

- **模块级错误隔离**：每个模块独立的 try-catch，单个失败不影响其他 7 个
- **状态追踪**：PENDING → INSTALLING → INSTALLED/FAILED/DISABLED 完整状态机
- **运行时控制**：支持 `disableModule()` / `enableModule()` 动态开关
- **健康报告**：`getStatusReport()` 输出每个模块的状态摘要

### 设计原则
- **稳定性优先**：异常隔离，单个 Hook 失败不影响其他
- **兼容性保证**：动态适配 Android 8.0 - 14 (API 26-34)
- **最小化影响**：避免过度拦截影响目标应用正常功能
- **主动调用**：提供反射通道支持外部主动调用
