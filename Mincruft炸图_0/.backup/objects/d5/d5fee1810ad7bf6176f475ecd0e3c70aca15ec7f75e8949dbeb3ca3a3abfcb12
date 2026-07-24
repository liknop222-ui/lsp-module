#!/bin/bash
# 方块联机 · 安卓PHP服务器启动脚本
# 用法: bash start.sh

echo "===== 方块联机 · 服务启动 ====="

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PORT=8080

echo "服务目录: $SCRIPT_DIR"
echo "监听端口: $PORT"
echo ""
echo "启动PHP内置服务器..."
echo "访问地址: http://localhost:$PORT"
echo "按 Ctrl+C 停止"
echo ""

cd "$SCRIPT_DIR"
php -S 0.0.0.0:$PORT -t "$SCRIPT_DIR/.." api.php 2>&1
