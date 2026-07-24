package com.hookguard.module.core;

import android.util.Pair;

import java.util.List;

/**
 * 反检测模块统一接口
 *
 * 所有检测对抗模块必须实现此接口，以便：
 * 1. 统一生命周期管理（安装/卸载/状态查询）
 * 2. 支持运行时动态开关
 * 3. 提供模块元数据便于监控和调试
 */
public interface IDetectionModule {

    /**
     * 模块唯一标识
     */
    String getModuleId();

    /**
     * 模块名称（用于日志和统计）
     */
    String getModuleName();

    /**
     * 模块分类（用于分组管理）
     * 可选值: startup, class_scan, dynamic_string, device_fingerprint,
     *        debug, file, native, environment
     */
    String getCategory();

    /**
     * 安装 Hook
     *
     * @param classLoader 目标应用的 ClassLoader
     * @param packageName 目标应用包名
     * @return 成功安装的 Hook 数量
     */
    int install(ClassLoader classLoader, String packageName);

    /**
     * 卸载此模块的所有 Hook
     */
    void uninstall();

    /**
     * 获取此模块安装的 Hook 信息列表
     * 用于调试和状态展示
     *
     * @return List of (Hook method name, target class)
     */
    List<Pair<String, String>> getInstalledHooks();

    /**
     * 模块是否已安装
     */
    boolean isInstalled();

    /**
     * 获取模块版本
     */
    default String getVersion() {
        return "1.0.0";
    }

    /**
     * 模块是否启用
     */
    default boolean isEnabled() {
        return true;
    }
}
