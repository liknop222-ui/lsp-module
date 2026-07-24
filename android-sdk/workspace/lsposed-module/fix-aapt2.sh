#!/bin/bash
# AAPT2 Termux 兼容性修复脚本
# 诊断并修复 AAPT2 在 Termux (ARM) 环境下的运行问题

set -e

echo "=== AAPT2 Termux Compatibility Fix ==="
echo ""

# 定位 AAPT2 缓存文件
AAPT2_CACHE=$(find ~/.gradle/caches/transforms-3 -path "*/aapt2-*-linux/aapt2" -type f 2>/dev/null | head -1)

if [ -z "$AAPT2_CACHE" ]; then
    echo "[WARN] No AAPT2 found in Gradle cache."
    echo "       Building once to trigger download..."
    echo "       After download completes (even if it fails), re-run this script."
    exit 0
fi

echo "[1] Found AAPT2: $AAPT2_CACHE"
echo ""

# 诊断文件类型
FILE_TYPE=$(file "$AAPT2_CACHE" 2>/dev/null)
echo "[2] File type: $FILE_TYPE"

if echo "$FILE_TYPE" | grep -q "ELF"; then
    echo ""
    echo "[DIAGNOSIS] AAPT2 is an x86_64 ELF binary."
    echo "           ARM CPU cannot natively execute x86_64 binaries."
    echo "           The 'Syntax error' occurs because the kernel falls back"
    echo "           to interpreting the binary as a shell script."
    echo ""

    # 方案1: 检查 Termux 是否有 qemu-user
    if command -v qemu-x86_64 &> /dev/null; then
        echo "[FIX A] qemu-x86_64 found. Creating wrapper..."
        # 备份原文件
        mv "$AAPT2_CACHE" "${AAPT2_CACHE}.x86_64"
        # 创建 qemu wrapper
        cat > "$AAPT2_CACHE" << QEMU_EOF
#!/data/data/com.termux/files/usr/bin/bash
exec qemu-x86_64 "${AAPT2_CACHE}.x86_64" "\$@"
QEMU_EOF
        chmod +x "$AAPT2_CACHE"
        echo "         Wrapper created successfully!"
        echo ""

    # 方案2: 使用 proot + qemu (需要安装)
    elif command -v proot &> /dev/null; then
        echo "[FIX B] proot found. Creating wrapper..."

        # 安装 qemu-user-x86-64 (如果需要)
        if ! command -v qemu-x86_64 &> /dev/null; then
            echo "         Installing qemu-user-x86-64..."
            pkg install -y qemu-user-x86-64 2>/dev/null || {
                echo "         [FAIL] Cannot install qemu-user-x86-64."
                echo "         Try: pkg install qemu-user-x86-64"
                exit 1
            }
        fi

        mv "$AAPT2_CACHE" "${AAPT2_CACHE}.x86_64"
        cat > "$AAPT2_CACHE" << QEMU_EOF2
#!/data/data/com.termux/files/usr/bin/bash
exec qemu-x86_64 "${AAPT2_CACHE}.x86_64" "\$@"
QEMU_EOF2
        chmod +x "$AAPT2_CACHE"
        echo "         Wrapper created successfully!"
        echo ""

    else
        echo "[FIX] Installing qemu-user-x86-64 for x86_64 binary support..."
        echo ""
        echo "Run these commands:"
        echo "  pkg install qemu-user-x86-64"
        echo ""
        echo "Then re-run this script."
        exit 1
    fi

elif echo "$FILE_TYPE" | grep -qi "script\|text\|bourne"; then
    echo ""
    echo "[DIAGNOSIS] AAPT2 is a shell script with broken shebang."
    echo ""

    # 修复 shebang
    if command -v termux-fix-shebang &> /dev/null; then
        echo "[FIX] Running termux-fix-shebang..."
        termux-fix-shebang "$AAPT2_CACHE"
    else
        echo "[FIX] Manually fixing shebang..."
        sed -i '1s|^#!/bin/bash|#!/data/data/com.termux/files/usr/bin/bash|' "$AAPT2_CACHE"
    fi
    echo "         Fixed!"
    echo ""

else
    echo ""
    echo "[UNKNOWN] File type not recognized: $FILE_TYPE"
    echo "         Please check the file manually:"
    echo "         head -5 $AAPT2_CACHE"
    exit 1
fi

# 验证修复
echo "[3] Verifying fix..."
echo ""
echo "File type after fix:"
file "$AAPT2_CACHE"

echo ""
echo "=== Done ==="
echo ""
echo "Now rebuild the project:"
echo "  ./gradlew clean assembleRelease"
