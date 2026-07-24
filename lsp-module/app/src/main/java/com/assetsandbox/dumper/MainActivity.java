package com.assetsandbox.dumper;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;

/**
 * 主 Activity - 配置和触发界面
 *
 * 功能:
 * 1. 显示当前状态
 * 2. 手动触发 dump
 * 3. 打开 dump 目录
 */
public class MainActivity extends Activity {

    private TextView statusText;
    private Handler handler;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 简单的代码构建 UI (无需 XML 布局)
        handler = new Handler(Looper.getMainLooper());

        android.widget.LinearLayout layout = new android.widget.LinearLayout(this);
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        layout.setPadding(32, 32, 32, 32);

        // 标题
        TextView title = new TextView(this);
        title.setText("Asset Sandbox Dumper");
        title.setTextSize(20);
        title.setPadding(0, 0, 0, 24);
        layout.addView(title);

        // 状态
        statusText = new TextView(this);
        statusText.setText("状态: 模块已安装\nDump目录: /storage/emulated/0/Download/dump-sandbox/\n\n" +
            "使用方法:\n" +
            "1. 在 LSPosed 中启用本模块\n" +
            "2. 勾选目标应用\n" +
            "3. 重启目标应用\n" +
            "4. 等待30秒自动dump\n" +
            "5. 或用下方按钮手动触发\n\n" +
            "命令行触发:\n" +
            "adb shell am broadcast -a com.assetsandbox.dumper.TRIGGER_DUMP\n");
        statusText.setTextSize(14);
        statusText.setPadding(0, 0, 0, 24);
        layout.addView(statusText);

        // 触发 dump 按钮
        Button dumpBtn = new Button(this);
        dumpBtn.setText("立即触发 Dump (广播)");
        dumpBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent("com.assetsandbox.dumper.TRIGGER_DUMP");
                sendBroadcast(intent);
                Toast.makeText(MainActivity.this, "已发送dump广播", Toast.LENGTH_SHORT).show();
            }
        });
        layout.addView(dumpBtn);

        // 检查目录按钮
        Button checkBtn = new Button(this);
        checkBtn.setText("检查 Dump 目录");
        checkBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                File dir = new File("/storage/emulated/0/Download/dump-sandbox/");
                if (dir.exists()) {
                    File[] files = dir.listFiles();
                    int count = files != null ? files.length : 0;
                    statusText.setText("Dump目录存在, 包含 " + count + " 个文件/目录\n" + dir.getAbsolutePath());
                } else {
                    statusText.setText("Dump目录不存在 (尚未dump)");
                }
            }
        });
        layout.addView(checkBtn);

        setContentView(layout);
    }
}
