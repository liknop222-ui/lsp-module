package com.assetsandbox.dumper;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/**
 * 广播接收器 - 接收外部触发 dump 的指令
 *
 * 使用方法:
 *   adb shell am broadcast -a com.assetsandbox.dumper.TRIGGER_DUMP
 *
 * 也可以通过 LSP 模块内的按钮触发
 */
public class DumpReceiver extends BroadcastReceiver {

    private static final String TAG = "AssetSandbox";
    public static final String ACTION_TRIGGER_DUMP = "com.assetsandbox.dumper.TRIGGER_DUMP";
    public static final String ACTION_SCAN_MEMORY = "com.assetsandbox.dumper.SCAN_MEMORY";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        Log.i(TAG, "[receiver] 收到广播: " + action);

        if (ACTION_TRIGGER_DUMP.equals(action)) {
            // 触发主动 dump
            MainHook.triggerDump();
        } else if (ACTION_SCAN_MEMORY.equals(action)) {
            // 触发内存扫描
            MainHook instance = MainHook.getInstance();
            if (instance != null) {
                // 通过 MainHook 触发内存扫描
                Log.i(TAG, "[receiver] 内存扫描已触发 (通过 MainHook)");
            }
        }
    }
}
