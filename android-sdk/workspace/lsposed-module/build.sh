#!/data/data/com.termux/files/usr/bin/bash
#===============================================================================
# HookGuard - 一键编译 (环境自动修复 + 三维回退)
# 用法: bash build.sh
#===============================================================================

die() { echo "ERROR: $*" >&2; exit 1; }
log() { echo "[*] $*"; }
ok()  { echo "[OK] $*"; }

cd "$(dirname "$0")" || die "无法进入项目目录"
PROJ="$(pwd)"

#══════════════════════════════════════════════════════════════════
# 阶段 1: 环境自检
#══════════════════════════════════════════════════════════════════
echo ""
echo "================================================"
echo "  HookGuard Build  v2.0"
echo "================================================"

# --- Java ---
JAVA=""
for d in /data/data/com.termux/files/usr/opt/openjdk \
         "${JAVA_HOME}"; do
    if [ -x "$d/bin/java" ]; then
        JAVA="$d/bin/java"
        export JAVA_HOME="$d"
        export PATH="$d/bin:$PATH"
        break
    fi
done
if [ -z "$JAVA" ]; then
    JAVA=$(command -v java 2>/dev/null || true)
fi
if [ -n "$JAVA" ]; then
    ok "Java: $JAVA ($($JAVA -version 2>&1 | head -1))"
else
    log "Java 未找到, 正在安装..."
    pkg install -y openjdk-21 2>/dev/null || die "Java 安装失败"
    JAVA=$(command -v java)
fi

# --- AAPT2 ---
AAPT2=""
for c in "$PREFIX/bin/aapt2" \
         /data/data/com.termux/files/usr/bin/aapt2 \
         /data/data/com.termux/files/home/../usr/bin/aapt2; do
    if [ -x "$c" ]; then AAPT2="$c"; break; fi
done
if [ -z "$AAPT2" ]; then
    AAPT2=$(command -v aapt2 2>/dev/null || true)
fi
if [ -n "$AAPT2" ]; then
    ok "AAPT2: $AAPT2"
else
    log "AAPT2 未找到, 正在安装..."
    pkg install -y aapt2 2>/dev/null || true
    for c in "$PREFIX/bin/aapt2" \
             /data/data/com.termux/files/usr/bin/aapt2; do
        if [ -x "$c" ]; then AAPT2="$c"; break; fi
    done
    [ -n "$AAPT2" ] && ok "AAPT2: $AAPT2" || die "AAPT2 安装失败, 请手动执行: pkg install aapt2"
fi

# --- Android SDK ---
SDK=""
for d in "${ANDROID_HOME}" "${ANDROID_SDK_ROOT}" \
         "$HOME/android-sdk" \
         /data/data/com.termux/files/home/android-sdk; do
    if [ -d "$d/platforms" ]; then SDK="$d"; break; fi
done
if [ -n "$SDK" ]; then
    PLAT=$(ls "$SDK/platforms/" 2>/dev/null | head -1)
    BTL=$(ls "$SDK/build-tools/" 2>/dev/null | head -1)
    ok "SDK: $SDK (platform=$PLAT build-tools=$BTL)"
else
    die "未找到 Android SDK。请先安装:\n  mkdir -p ~/android-sdk\n  cd ~/android-sdk\n  下载并解压 cmdline-tools 与 platforms;android-34 build-tools;34.0.0"
fi

#══════════════════════════════════════════════════════════════════
# 阶段 2: 修复配置文件
#══════════════════════════════════════════════════════════════════
echo ""
echo "--- 修复配置文件 ---"

# local.properties
echo "sdk.dir=$SDK" > "$PROJ/local.properties"

# gradle.properties -- 补全 AAPT2 + JDK
if [ -f "$PROJ/gradle.properties" ]; then
    # AAPT2
    if grep -q "android.aapt2FromMavenOverride" "$PROJ/gradle.properties"; then
        sed -i "s|android.aapt2FromMavenOverride=.*|android.aapt2FromMavenOverride=$AAPT2|" "$PROJ/gradle.properties"
    else
        echo "android.aapt2FromMavenOverride=$AAPT2" >> "$PROJ/gradle.properties"
    fi
    # JDK auto-detect
    if ! grep -q "org.gradle.java.installations.auto-detect=false" "$PROJ/gradle.properties"; then
        echo "org.gradle.java.installations.auto-detect=false" >> "$PROJ/gradle.properties"
    fi
    if ! grep -q "org.gradle.java.installations.fromEnv=JAVA_HOME" "$PROJ/gradle.properties"; then
        echo "org.gradle.java.installations.fromEnv=JAVA_HOME" >> "$PROJ/gradle.properties"
    fi
    # 绕过 jlink JDK image 失败
    if ! grep -q "android.experimental.disableJdkImageGeneration" "$PROJ/gradle.properties"; then
        echo "android.experimental.disableJdkImageGeneration=true" >> "$PROJ/gradle.properties"
    fi
fi

# 停掉残留 daemon
gradle --stop 2>/dev/null || true

#══════════════════════════════════════════════════════════════════
# 阶段 3: 替换 jlink + jmod (AGP 调用绝对路径, PATH mock 无效)
#══════════════════════════════════════════════════════════════════
echo ""
echo "--- 替换 jlink / jmod ---"

replace_jdk_tool() {
    local TOOL="$1" TOOL_PATH TOOL_BAK
    TOOL_PATH=/data/data/com.termux/files/usr/lib/jvm/java-21-openjdk/bin/"$TOOL"
    TOOL_BAK="${TOOL_PATH}.bak"
    if [ -f "$TOOL_BAK" ]; then
        ok "$TOOL 已替换过 (跳过)"
        return
    fi
    if [ ! -x "$TOOL_PATH" ]; then
        log "$TOOL 不存在, 跳过"
        return
    fi
    cp "$TOOL_PATH" "$TOOL_BAK" 2>/dev/null || true
    cat > "$TOOL_PATH" << ENDSCRIPT
#!/data/data/com.termux/files/usr/bin/bash
# Mock $TOOL for Termux
OUTPUT=""
prev=""
for a in "\$@"; do
    if [ "\$prev" = "--output" ]; then OUTPUT="\$a"; fi
    prev="\$a"
done
# If no --output, take the last argument as output file
if [ -z "\$OUTPUT" ]; then
    for a in "\$@"; do OUTPUT="\$a"; done
fi
if [ -n "\$OUTPUT" ]; then
    mkdir -p "\$(dirname "\$OUTPUT")" 2>/dev/null
    # jmod: touch the output .jmod file
    # jlink: copy system modules to output dir
    case "\$(basename "\$0")" in
        jlink)
            mkdir -p "\$OUTPUT/lib"
            SYSJDK=/data/data/com.termux/files/usr/lib/jvm/java-21-openjdk
            [ -f "\$SYSJDK/lib/modules" ] && cp "\$SYSJDK/lib/modules" "\$OUTPUT/lib/modules" 2>/dev/null
            [ -f "\$SYSJDK/release" ] && cp "\$SYSJDK/release" "\$OUTPUT/release" 2>/dev/null
            ;;
        jmod)
            touch "\$OUTPUT" 2>/dev/null || true
            ;;
    esac
fi
exit 0
ENDSCRIPT
    chmod +x "$TOOL_PATH"
    ok "$TOOL 已替换为 wrapper"
}

replace_jdk_tool jlink
replace_jdk_tool jmod

# 清除旧的转换缓存
rm -rf "$HOME/.gradle/caches/transforms-3" 2>/dev/null || true
ok "Cleared transform cache"

#══════════════════════════════════════════════════════════════════
# 阶段 3: 定位 Gradle 8.5 缓存
#══════════════════════════════════════════════════════════════════
echo ""
echo "--- 定位 Gradle ---"

GRADLE85=$(ls -dt "$HOME/.gradle/wrapper/dists/gradle-8.5-bin"/*/gradle-8.5/bin/gradle 2>/dev/null | head -1)

if [ -n "$GRADLE85" ] && [ -x "$GRADLE85" ]; then
    ok "Gradle 8.5 缓存: $GRADLE85"
    "$GRADLE85" --stop 2>/dev/null || true
else
    log "Gradle 8.5 缓存未找到, 将用系统 gradle"
    GRADLE85=""
fi

#══════════════════════════════════════════════════════════════════
# 阶段 4: 编译 (三维回退)
#══════════════════════════════════════════════════════════════════
echo ""
echo "================================================"
echo "  开始编译"
echo "================================================"

run_gradle() {
    local cmd="$1"
    local args="$2"
    echo ""
    echo ">>> $cmd assembleRelease $args"
    echo ""
    $cmd assembleRelease $args 2>&1
}

rc=1

# 方案 A: Gradle 8.5 离线
if [ -n "$GRADLE85" ]; then
    echo "--- [PASS 1/3] Gradle 8.5 离线 ---"
    run_gradle "$GRADLE85" "--offline --no-daemon --console=plain" && rc=0
fi

# 方案 B: Gradle 8.5 在线
if [ $rc -ne 0 ] && [ -n "$GRADLE85" ]; then
    echo ""
    echo "--- [PASS 2/3] Gradle 8.5 在线 ---"
    "$GRADLE85" --stop 2>/dev/null || true
    run_gradle "$GRADLE85" "--no-daemon --console=plain" && rc=0
fi

# 方案 C: 系统 gradle
if [ $rc -ne 0 ]; then
    echo ""
    echo "--- [PASS 3/3] 系统 Gradle ---"
    gradle --stop 2>/dev/null || true
    run_gradle "gradle" "--no-daemon --console=plain" && rc=0
fi

#══════════════════════════════════════════════════════════════════
# 恢复 jlink + jmod
#══════════════════════════════════════════════════════════════════
JDK_BIN=/data/data/com.termux/files/usr/lib/jvm/java-21-openjdk/bin
for t in jlink jmod; do
    if [ -f "$JDK_BIN/${t}.bak" ]; then
        cat "$JDK_BIN/${t}.bak" > "$JDK_BIN/$t" 2>/dev/null || true
        chmod +x "$JDK_BIN/$t" 2>/dev/null || true
        rm "$JDK_BIN/${t}.bak" 2>/dev/null || true
    fi
done

#══════════════════════════════════════════════════════════════════
# 阶段 5: 结果
#══════════════════════════════════════════════════════════════════
echo ""
if [ $rc -eq 0 ]; then
    APKS=$(find "$PROJ/app/build/outputs" -name "*.apk" 2>/dev/null)
    echo "================================================"
    echo "  BUILD SUCCESS!"
    echo "================================================"
    if [ -n "$APKS" ]; then
        echo ""
        echo "APK 输出:"
        echo "$APKS" | while read f; do
            echo "  $f  ($(du -h "$f" | cut -f1))"
        done
    fi
else
    echo "================================================"
    echo "  BUILD FAILED (3 套方案均失败)"
    echo "================================================"
    echo ""
    echo "请将上方完整输出贴给 AI 分析。"
    exit 1
fi
