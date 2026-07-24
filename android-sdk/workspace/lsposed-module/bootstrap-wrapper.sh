#!/bin/bash
# HookGuard Gradle Wrapper 引导脚本
# 解决：系统 Gradle 9.6.1 无法解析 AGP 8.2.0 导致 wrapper 生成失败
# 策略：在空目录中生成 wrapper（无需插件），然后复制到项目

set -e

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
TEMP_DIR=$(mktemp -d)
GRADLE_VERSION="8.5"

echo "=== HookGuard Gradle Wrapper Bootstrap ==="
echo "Project dir: $PROJECT_DIR"
echo "Temp dir:    $TEMP_DIR"

# 步骤 1: 在空项目中生成 wrapper
echo ""
echo "[1/3] Generating wrapper in temp directory..."
cd "$TEMP_DIR"

# 创建有效的空 Gradle 项目
echo 'rootProject.name = "temp"' > settings.gradle

cat > build.gradle << 'EOF'
wrapper {
    gradleVersion = "8.5"
}
EOF

# 生成 wrapper
echo "Running: gradle wrapper --gradle-version ${GRADLE_VERSION}"
gradle wrapper --gradle-version "$GRADLE_VERSION"

echo ""
echo "[OK] Wrapper generated"

# 检查生成的文件
echo ""
echo "Generated files:"
ls -la gradlew gradle/wrapper/gradle-wrapper.jar 2>/dev/null || echo "(checking...)"

# 步骤 2: 复制 wrapper 文件到项目
echo ""
echo "[2/3] Copying wrapper files to project..."

cp gradlew "$PROJECT_DIR/gradlew"
chmod +x "$PROJECT_DIR/gradlew"
echo "  [OK] gradlew"

cp gradlew.bat "$PROJECT_DIR/gradlew.bat" 2>/dev/null || true

mkdir -p "$PROJECT_DIR/gradle/wrapper"
cp gradle/wrapper/gradle-wrapper.jar "$PROJECT_DIR/gradle/wrapper/"
echo "  [OK] gradle/wrapper/gradle-wrapper.jar"

# 步骤 3: 验证
echo ""
echo "[3/3] Verifying..."
cd "$PROJECT_DIR"

if [ -f "gradlew" ] && [ -f "gradle/wrapper/gradle-wrapper.jar" ]; then
    echo "[OK] Wrapper bootstrap complete!"
    ls -la gradlew gradle/wrapper/gradle-wrapper.jar

    echo ""
    echo "=============================================="
    echo "Run build:"
    echo "  ./gradlew clean assembleRelease"
    echo "=============================================="
else
    echo "[FAIL] Some wrapper files are missing!"
    echo "  gradlew:       $(test -f gradlew && echo OK || echo MISSING)"
    echo "  wrapper jar:   $(test -f gradle/wrapper/gradle-wrapper.jar && echo OK || echo MISSING)"
    exit 1
fi

# 清理
rm -rf "$TEMP_DIR"
