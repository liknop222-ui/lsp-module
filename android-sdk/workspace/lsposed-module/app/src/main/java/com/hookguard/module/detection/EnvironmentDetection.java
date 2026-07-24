package com.hookguard.module.detection;

import com.hookguard.module.core.HookRegistry;
import com.hookguard.module.core.IDetectionModule;
import com.hookguard.module.util.Logger;

import android.util.Pair;

import java.util.ArrayList;
import java.util.Collections;
import java.net.NetworkInterface;
import java.util.List;

import de.robv.android.xposed.XC_MethodHook;

/**
 * 环境完整性检测对抗
 *
 * 对抗目标：
 * 1. Frida 端口扫描检测——拦截 Socket 连接检测
 * 2. 代理检测——隐藏 HTTP/SOCKS 代理设置
 * 3. 虚拟环境检测——伪装为真实设备环境
 * 4. SELinux 状态检测——伪装为 Enforcing
 * 5. ADB 状态检测——隐藏 ADB 调试状态
 * 6. 网络环境检测——隐藏 VPN/代理痕迹
 */
public class EnvironmentDetection implements IDetectionModule {

    private static final String MODULE_ID = "environment";
    private static final String MODULE_NAME = "Environment Detection Bypass";
    private static final String CATEGORY = "environment";

    private boolean mInstalled = false;

    /**
     * Frida 默认监听端口
     */
    private static final int[] FRIDA_PORTS = {27042, 27043, 27047, 27048};

    /**
     * 安装所有环境完整性检测对抗 Hook
     *
     * @return 成功安装的 Hook 数量
     */
    @Override
    public int install(ClassLoader classLoader, String packageName) {
        hookSocketConnect(classLoader);
        hookNetworkInterface(classLoader);
        hookProxySettings(classLoader);
        hookSettingsSecure(classLoader);
        mInstalled = true;
        Logger.i("EnvironmentDetection installed for: " + packageName);
        return HookRegistry.getInstance().getHookCountByCategory(CATEGORY);
    }

    @Override
    public void uninstall() {
        HookRegistry.getInstance().unregisterCategory(CATEGORY);
        mInstalled = false;
        Logger.i("EnvironmentDetection uninstalled");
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

    // ========== Socket 连接拦截 ==========

    /**
     * 拦截 Socket.connect() 和 InetSocketAddress 创建
     * 防止检测方通过连接 Frida 端口来检测 Frida 是否运行
     *
     * 当检测方尝试连接 127.0.0.1:27042 时，直接抛出连接被拒绝异常
     */
    private void hookSocketConnect(ClassLoader classLoader) {
        try {
            // 拦截 java.net.Socket.connect(SocketAddress, int)
            HookRegistry.getInstance().registerWithParams(
                    "java.net.Socket",
                    "connect",
                    CATEGORY,
                    "Intercept Socket.connect to block Frida port scanning",
                    classLoader,
                    new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            if (param.args.length == 0) return;
                            try {
                                java.net.SocketAddress addr =
                                        (java.net.SocketAddress) param.args[0];
                                String addrStr = addr.toString();

                                // 检查是否为本地 Frida 端口
                                for (int port : FRIDA_PORTS) {
                                    if (addrStr.contains(":" + port) || addrStr.contains("/" + port)) {
                                        // 替换连接目标到不可达端口，让连接快速失败
                                        param.setThrowable(new java.net.ConnectException(
                                                "Connection refused"));
                                        Logger.safe("Blocked Frida port connection: " + addrStr);
                                        return;
                                    }
                                }
                            } catch (Throwable t) {
                                // 静默失败
                            }
                        }
                    },
                    java.net.SocketAddress.class, int.class
            );
        } catch (Throwable t) {
            Logger.safe("Socket.connect hook skipped: " + t.getMessage());
        }
    }

    // ========== 网络接口信息隐藏 ==========

    /**
     * 拦截 NetworkInterface.getNetworkInterfaces()
     * 隐藏 tun/tap/ppp 等 VPN 接口
     */
    private void hookNetworkInterface(ClassLoader classLoader) {
        try {
            HookRegistry.getInstance().register(
                    "java.net.NetworkInterface",
                    "getNetworkInterfaces",
                    CATEGORY,
                    "Hide VPN network interfaces",
                    classLoader,
                    new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            @SuppressWarnings("unchecked")
                            java.util.Enumeration<NetworkInterface> ifaces =
                                    (java.util.Enumeration<NetworkInterface>) param.getResult();
                            if (ifaces == null) return;

                            // 过滤 VPN 接口
                            java.util.List<NetworkInterface> filtered = new java.util.ArrayList<>();
                            while (ifaces.hasMoreElements()) {
                                NetworkInterface ni = ifaces.nextElement();
                                String name = ni.getName();
                                if (name == null || (!name.startsWith("tun")
                                        && !name.startsWith("tap")
                                        && !name.startsWith("ppp"))) {
                                    filtered.add(ni);
                                }
                            }
                            param.setResult(Collections.enumeration(filtered));
                        }
                    }
            );
        } catch (Throwable t) {
            Logger.safe("NetworkInterface hook skipped: " + t.getMessage());
        }
    }

    // ========== 代理设置隐藏 ==========

    /**
     * 拦截 System.getProperty("http.proxyHost") 等代理相关的系统属性读取
     */
    private void hookProxySettings(ClassLoader classLoader) {
        try {
            HookRegistry.getInstance().registerWithParams(
                    "java.lang.System",
                    "getProperty",
                    CATEGORY,
                    "Hide proxy configuration from System properties",
                    classLoader,
                    new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            String key = (String) param.args[0];
                            if (key != null) {
                                String lower = key.toLowerCase();
                                if (lower.contains("proxy")
                                        || lower.contains("socks")
                                        || lower.contains("http.agent")
                                        || lower.contains("vpn")) {
                                    // 返回默认值或 null，伪装为无代理环境
                                    param.setResult(null);
                                    Logger.safe("Hid proxy property: " + key);
                                }
                            }
                        }
                    },
                    String.class
            );
        } catch (Throwable t) {
            Logger.safe("System.getProperty hook skipped: " + t.getMessage());
        }
    }

    // ========== 安全设置隐藏 ==========

    /**
     * 拦截 Settings.Secure / Settings.Global 中的调试相关设置
     * - adb_enabled (ADB 调试状态)
     * - development_settings_enabled
     * - install_non_market_apps
     */
    private void hookSettingsSecure(ClassLoader classLoader) {
        try {
            // 拦截 Settings.Secure.getString()
            HookRegistry.getInstance().registerWithParams(
                    "android.provider.Settings$Secure",
                    "getString",
                    CATEGORY,
                    "Hide ADB and debug settings from Settings.Secure",
                    classLoader,
                    new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            if (param.args.length < 2) return;
                            String key = (String) param.args[1];
                            if (key != null) {
                                if (key.equals("adb_enabled")
                                        || key.equals("development_settings_enabled")) {
                                    param.setResult("0");
                                    Logger.safe("Hid settings key: " + key);
                                }
                            }
                        }
                    },
                    android.content.ContentResolver.class, String.class
            );

            // 拦截 Settings.Global.getString()
            HookRegistry.getInstance().registerWithParams(
                    "android.provider.Settings$Global",
                    "getString",
                    CATEGORY,
                    "Hide debug settings from Settings.Global",
                    classLoader,
                    new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            if (param.args.length < 2) return;
                            String key = (String) param.args[1];
                            if (key != null) {
                                if (key.equals("adb_enabled")
                                        || key.equals("development_settings_enabled")) {
                                    param.setResult("0");
                                }
                            }
                        }
                    },
                    android.content.ContentResolver.class, String.class
            );
        } catch (Throwable t) {
            Logger.safe("Settings hook skipped: " + t.getMessage());
        }
    }
}
