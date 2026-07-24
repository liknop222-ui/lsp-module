package com.hookguard.module.detection;

import com.hookguard.module.core.HookRegistry;
import com.hookguard.module.core.IDetectionModule;
import com.hookguard.module.util.Logger;

import android.util.Pair;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import de.robv.android.xposed.XC_MethodHook;

/**
 * 设备指纹与模拟器检测对抗
 *
 * 对抗目标：
 * 1. Build.* 属性伪装（tags, fingerprint, hardware, model, brand 等）
 * 2. SystemProperties.get() 拦截
 * 3. Build 类静态字段动态修改
 * 4. 模拟器特征属性拦截
 * 5. 硬件特征伪装（CPU、GPU、传感器）
 */
public class DeviceFingerprint implements IDetectionModule {

    private static final String MODULE_ID = "device_fingerprint";
    private static final String MODULE_NAME = "Device Fingerprint Bypass";
    private static final String CATEGORY = "device_fingerprint";

    private boolean mInstalled = false;

    /**
     * 模拟器特征属性 -> 真机伪装值
     */
    private static final Map<String, String> EMULATOR_PROPS = new HashMap<String, String>() {{
        // ro.build.tags: 模拟器通常为 test-keys，伪装为 release-keys
        put("ro.build.tags", "release-keys");
        // ro.kernel.qemu: 模拟器特征，伪装为空（不存在）
        put("ro.kernel.qemu", "");
        // ro.hardware: goldfish/ranchu 是模拟器特征，伪装为常见真机硬件
        put("ro.hardware", "qcom");
        // ro.build.type: 模拟器通常为 userdebug/eng，伪装为 user
        put("ro.build.type", "user");
        // ro.secure: 模拟器通常为 0
        put("ro.secure", "1");
        // ro.debuggable
        put("ro.debuggable", "0");
        // ro.build.flavor: 模拟器通常包含 sdk
        put("ro.build.flavor", "aosp_arm64-user");
        // ro.product.brand
        put("ro.product.brand", "Xiaomi");
        // ro.product.manufacturer
        put("ro.product.manufacturer", "Xiaomi");
        // ro.product.model
        put("ro.product.model", "Mi 11");
        // ro.product.name
        put("ro.product.name", "venus");
        // ro.product.device
        put("ro.product.device", "venus");
        // ro.build.fingerprint
        put("ro.build.fingerprint",
                "Xiaomi/venus_global/venus:13/TKQ1.220807.001/V14.0.5.0.TKBMIXM:user/release-keys");
        // ro.build.version.security_patch
        put("ro.build.version.security_patch", "2024-12-01");
        // ro.build.version.sdk
        put("ro.build.version.sdk", "33");
        // gsm.version.baseband
        put("gsm.version.baseband", "MPSS.HI.4.0.c1-00121-1107_2124_0bd6f5e3ce");
        // ro.board.platform
        put("ro.board.platform", "lahaina");
        // ro.boot.hardware
        put("ro.boot.hardware", "qcom");
        // init.svc.adbd: 模拟器通常开启 ADB 调试
        put("init.svc.adbd", "stopped");
        // ro.build.characteristics: 模拟器可能为 emulator
        put("ro.build.characteristics", "default");
        // ro.build.description
        put("ro.build.description", "venus_global-user 13 TKQ1.220807.001 V14.0.5.0.TKBMIXM release-keys");
        // ro.build.user
        put("ro.build.user", "builder");
        // ro.build.host
        put("ro.build.host", "m1-nj-cm5-build01");
        // gsm.sim.operator.iso-country: 模拟器可能无 SIM 卡
        put("gsm.sim.operator.iso-country", "cn");
        put("gsm.sim.operator.numeric", "46000");
        put("gsm.sim.operator.alpha", "中国移动");
        put("gsm.sim.state", "READY");
        put("gsm.network.type", "LTE");
        // net.hostname
        put("net.hostname", "android-abcdef0123456789");
    }};

    /**
     * 安装所有设备指纹对抗 Hook
     *
     * @return 成功安装的 Hook 数量
     */
    @Override
    public int install(ClassLoader classLoader, String packageName) {
        hookSystemPropertiesGet(classLoader);
        mInstalled = true;
        Logger.i("DeviceFingerprint installed for: " + packageName);
        return HookRegistry.getInstance().getHookCountByCategory(CATEGORY);
    }

    @Override
    public void uninstall() {
        HookRegistry.getInstance().unregisterCategory(CATEGORY);
        mInstalled = false;
        Logger.i("DeviceFingerprint uninstalled");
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

    // ========== SystemProperties.get 拦截 ==========

    /**
     * 拦截 android.os.SystemProperties.get(String)
     * 这是 Build 属性获取的核心入口
     */
    private void hookSystemPropertiesGet(ClassLoader classLoader) {
        HookRegistry.getInstance().registerWithParams(
                "android.os.SystemProperties",
                "get",
                CATEGORY,
                "Fake system properties for device fingerprint bypass",
                classLoader,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        if (param.args.length == 0) return;
                        String key = (String) param.args[0];

                        // 检查是否需要伪装
                        if (key != null && EMULATOR_PROPS.containsKey(key)) {
                            String fakeValue = EMULATOR_PROPS.get(key);
                            String defaultValue = param.args.length > 1
                                    ? (String) param.args[1] : "";

                            // 只有包含敏感属性才伪装（空值表示直接返回默认值）
                            if (!fakeValue.isEmpty()) {
                                param.setResult(fakeValue);
                                Logger.safe("Faked SystemProperties.get(\"" + key
                                        + "\") -> \"" + fakeValue + "\"");
                            }
                        }
                    }
                },
                String.class
        );

        // 拦截 SystemProperties.get(String, String) 重载
        HookRegistry.getInstance().registerWithParams(
                "android.os.SystemProperties",
                "get",
                CATEGORY,
                "Fake system properties (2-arg overload) for device fingerprint bypass",
                classLoader,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        if (param.args.length < 2) return;
                        String key = (String) param.args[0];
                        if (key != null && EMULATOR_PROPS.containsKey(key)) {
                            String fakeValue = EMULATOR_PROPS.get(key);
                            if (!fakeValue.isEmpty()) {
                                param.setResult(fakeValue);
                            }
                        }
                    }
                },
                String.class, String.class
        );
    }
}
