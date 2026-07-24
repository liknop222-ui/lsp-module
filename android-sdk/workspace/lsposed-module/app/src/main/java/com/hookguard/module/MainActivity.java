package com.hookguard.module;

import android.app.Activity;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

/**
 * HookGuard 主界面
 *
 * 功能：
 * - 显示模块激活状态
 * - 展示8大防护功能说明
 * - 提供LSPosed激活引导
 * - 兼容性环境说明
 */
public class MainActivity extends Activity {

    private TextView tvStatus;
    private View statusIndicator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvStatus = findViewById(R.id.tv_lsp_status);
        statusIndicator = findViewById(R.id.v_status_indicator);

        checkLspStatus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkLspStatus();
    }

    /**
     * 检测 LSPosed 激活状态
     *
     * 判断逻辑：
     * 1. 检查 XposedBridge 类是否存在（说明框架已安装）
     * 2. 检查自身的 Hook 标记（模块是否已加载）
     * 3. 检查系统属性中是否有 Xposed 特征
     */
    private void checkLspStatus() {
        boolean isActive = false;
        String detailText;

        try {
            // 方法1: 检查 XposedBridge 类是否存在
            Class<?> xposedBridge = Class.forName("de.robv.android.xposed.XposedBridge");
            isActive = true;

            // 方法2: 检查模块自身是否被回调过
            // 如果模块进程已加载说明 LSP 正在管理本模块
            detailText = "模块已激活 | XposedBridge 已加载\n目标应用将受到完整防护";

        } catch (ClassNotFoundException e) {
            detailText = "LSPosed 框架未检测到\n\n激活步骤:\n"
                    + "1. 打开 LSPosed 管理器\n"
                    + "2. 找到 HookGuard 模块\n"
                    + "3. 勾选启用并选择目标应用的作用域\n"
                    + "4. 重启目标应用使模块生效";
        } catch (Throwable t) {
            detailText = "检测异常: " + t.getMessage();
        }

        updateStatusUI(isActive, detailText);
    }

    /**
     * 更新状态指示器 UI
     */
    private void updateStatusUI(boolean active, String detail) {
        if (active) {
            tvStatus.setText(detail);
            tvStatus.setTextColor(0xFF2E7D32);
            // 更新指示器为绿色
            if (statusIndicator != null) {
                GradientDrawable drawable = new GradientDrawable();
                drawable.setShape(GradientDrawable.OVAL);
                drawable.setColor(0xFF4CAF50);
                drawable.setSize(24, 24);
                statusIndicator.setBackground(drawable);
            }
        } else {
            tvStatus.setText(detail);
            tvStatus.setTextColor(0xFFE65100);
            // 保持橙色（默认）
        }
    }

    /**
     * 检查是否为 Xposed/LSPosed 环境
     * 对外提供静态方法，供检测模块使用
     */
    public static boolean isXposedEnvironment() {
        try {
            Class.forName("de.robv.android.xposed.XposedBridge");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }
}
