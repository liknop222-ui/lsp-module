#!/data/data/com.termux/files/usr/bin/sh
# 等待系统和网络就绪
sleep 15

# Shizuku start script 路径
SHIZUKU_SCRIPT="/data/user/0/moe.shizuku.privileged.api/start.sh"

# 先尝试直接用 shizuku 自带脚本（需要无线调试已配对连接）
# 扫描无线调试端口（Android无线调试通常在37000-43000范围）
for port in $(seq 37000 37100) $(seq 41000 41100); do
    timeout 0.3 bash -c "echo >/dev/tcp/127.0.0.1/$port" 2>/dev/null
    if [ $? -eq 0 ]; then
        # 尝试通过adb连接
        adb connect 127.0.0.1:$port 2>/dev/null
        sleep 1
        adb -s 127.0.0.1:$port shell sh "$SHIZUKU_SCRIPT" 2>/dev/null
        if [ $? -eq 0 ]; then
            # 发送通知确认
            termux-notification --title "Shizuku" --content "已自动激活" --id shizuku 2>/dev/null
            exit 0
        fi
    fi
done

# 备用：尝试默认端口5555
adb connect 127.0.0.1:5555 2>/dev/null
sleep 1
adb shell sh "$SHIZUKU_SCRIPT" 2>/dev/null
if [ $? -eq 0 ]; then
    termux-notification --title "Shizuku" --content "已自动激活" --id shizuku 2>/dev/null
fi
