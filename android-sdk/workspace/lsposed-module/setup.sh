#!/bin/bash
# HookGuard Project Setup
# 在首次 clone 后运行：bash setup.sh

set -e

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$SCRIPT_DIR"

echo "=== HookGuard Project Setup ==="
echo ""

# 检查 Java 环境
if ! command -v java &> /dev/null; then
    echo "[ERROR] Java not found. Please install JDK 11+."
    exit 1
fi
echo "[OK] Java: $(java -version 2>&1 | head -1)"

# 检查 Android SDK
if [ -z "$ANDROID_HOME" ] && [ -z "$ANDROID_SDK_ROOT" ]; then
    echo "[WARN] ANDROID_HOME not set. Attempting to auto-detect..."
    if [ -d "$HOME/Android/Sdk" ]; then
        export ANDROID_HOME="$HOME/Android/Sdk"
        echo "[OK] Found Android SDK at $ANDROID_HOME"
    elif [ -d "/opt/android-sdk" ]; then
        export ANDROID_HOME="/opt/android-sdk"
        echo "[OK] Found Android SDK at $ANDROID_HOME"
    elif [ -d "$HOME/android-sdk" ]; then
        export ANDROID_HOME="$HOME/android-sdk"
        echo "[OK] Found Android SDK at $ANDROID_HOME"
    else
        echo "[WARN] Android SDK not detected."
        echo "       Build will fail without Android SDK."
        echo "       Set ANDROID_HOME or create local.properties with sdk.dir"
    fi
else
    echo "[OK] Android SDK: ${ANDROID_HOME:-$ANDROID_SDK_ROOT}"
fi

# 生成 local.properties
if [ -n "${ANDROID_HOME:-$ANDROID_SDK_ROOT}" ] && [ ! -f "local.properties" ]; then
    echo "sdk.dir=${ANDROID_HOME:-$ANDROID_SDK_ROOT}" > local.properties
    echo "[OK] Created local.properties"
fi

# 生成 Gradle Wrapper（如果不存在）
if [ ! -f "gradle/wrapper/gradle-wrapper.jar" ]; then
    echo ""
    echo "[INFO] Gradle Wrapper JAR not found, bootstrapping..."
    echo ""

    if command -v gradle &> /dev/null; then
        # 使用 bootstrap 脚本在空目录生成 wrapper（绕过 AGP 版本不兼容问题）
        bash "$SCRIPT_DIR/bootstrap-wrapper.sh"
    else
        echo "[ERROR] 'gradle' command not found."
        echo "        Please install Gradle or open this project in Android Studio."
        echo "        Android Studio will auto-generate the wrapper on import."
        exit 1
    fi
else
    echo "[OK] Gradle Wrapper found"

    # 检查 gradlew 是否存在且可执行
    if [ ! -x "gradlew" ]; then
        echo "[WARN] gradlew not executable, fixing..."
        chmod +x gradlew 2>/dev/null || true
    fi
fi

echo ""
echo "=== Setup Complete ==="
echo ""
echo "Quick start:"
echo "  ./gradlew assembleDebug    # Build debug APK"
echo "  ./gradlew assembleRelease  # Build release APK"
echo ""
echo "Output APK: app/build/outputs/apk/debug/app-debug.apk"
