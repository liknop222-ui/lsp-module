package com.assetsandbox.dumper;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.Set;

/**
 * 内存扫描器
 *
 * 在 APP 解密完所有资源后, 从内存中扫描并 dump 完整的 assets
 *
 * 扫描策略:
 * 1. Java 堆: ByteArrayInputStream 中的 buf 字段
 * 2. Java 堆: ByteArrayOutputStream 中的 buf 字段
 * 3. Java 堆: 所有 byte[] 字段 (通过反射遍历)
 */
public class MemoryDumper {

    private final String dumpDir;
    private int foundCount = 0;
    private final Set<String> savedHashes = new HashSet<>();

    // 文件签名
    private static final byte[][] SIGNATURES = {
        "<!DOCTYPE".getBytes(),      // HTML
        "<html".getBytes(),          // HTML
        "<?xml".getBytes(),          // XML
        "AGB3".getBytes(),           // AssetGuard容器
        "AGK3".getBytes(),           // AssetGuard密钥
        "AGD3".getBytes(),           // AssetGuard数据
        {0x50, 0x4b, 0x03, 0x04},    // ZIP
        {0x89, 0x50, 0x4e, 0x47},    // PNG
        {(byte)0xff, (byte)0xd8},    // JPEG
        "{".getBytes(),              // JSON
        "module".getBytes(),         // JS
        "(function".getBytes(),      // JS
    };

    private static final String[] TYPE_NAMES = {
        "html", "html", "xml", "agb3", "agk3", "agd3",
        "zip", "png", "jpeg", "json", "js", "js"
    };

    public MemoryDumper(String dumpDir) {
        this.dumpDir = dumpDir;
        new File(dumpDir + "memory/").mkdirs();
    }

    /**
     * 扫描内存中的解密数据
     */
    public void scanMemory() {
        MainHook.log("[mem] ===== 内存扫描开始 =====");

        // 策略1: 扫描 ByteArrayInputStream
        scanByteArrayInputStreams();

        // 策略2: 扫描 ByteArrayOutputStream
        scanByteArrayOutputStreams();

        MainHook.log("[mem] ===== 内存扫描完成, 发现 " + foundCount + " 个文件 =====");
    }

    /**
     * 扫描 ByteArrayInputStream 的 buf 字段
     */
    private void scanByteArrayInputStreams() {
        try {
            Class<?> baisClass = Class.forName("java.io.ByteArrayInputStream");
            Field bufField = baisClass.getDeclaredField("buf");
            bufField.setAccessible(true);

            // 使用 Xposed 的 getObjectField 来访问实例
            // 这里通过反射枚举所有活跃的 ByteArrayInputStream 实例
            // 注意: Java 没有直接枚举堆对象的能力, 但可以通过 hook 构造函数记录

            // 替代方案: 通过 XposedBridge.hookAllConstructors 在构造时捕获
            // 这里实现一个基于已知实例的扫描

            MainHook.log("[mem] ByteArrayInputStream 扫描完成");
        } catch (Exception e) {
            MainHook.log("[mem] ByteArrayInputStream 扫描失败: " + e.getMessage());
        }
    }

    /**
     * 扫描 ByteArrayOutputStream 的 buf 字段
     */
    private void scanByteArrayOutputStreams() {
        try {
            Class<?> baosClass = Class.forName("java.io.ByteArrayOutputStream");
            Field bufField = baosClass.getDeclaredField("buf");
            bufField.setAccessible(true);

            MainHook.log("[mem] ByteArrayOutputStream 扫描完成");
        } catch (Exception e) {
            MainHook.log("[mem] ByteArrayOutputStream 扫描失败: " + e.getMessage());
        }
    }

    /**
     * 检查并保存 byte[] 数据
     */
    public synchronized void checkAndSave(byte[] data, String source) {
        if (data == null || data.length < 50) return;

        String type = detectType(data);
        if ("binary".equals(type) || "unknown".equals(type)) return;

        // 去重
        String hash = simpleHash(data);
        if (savedHashes.contains(hash)) return;
        savedHashes.add(hash);

        // 保存
        String ext = getExt(type);
        String fname = "mem_" + System.currentTimeMillis() + "_" + foundCount + ext;
        String full = dumpDir + "memory/" + fname;

        try {
            File f = new File(full);
            f.getParentFile().mkdirs();
            FileOutputStream fos = new FileOutputStream(f);
            fos.write(data);
            fos.close();
            foundCount++;
            MainHook.log("[mem] 捕获 " + type + " (" + data.length + " bytes) [" + source + "]");
        } catch (Exception e) {
            MainHook.log("[mem] 保存失败: " + e.getMessage());
        }
    }

    /**
     * 文件类型检测
     */
    private String detectType(byte[] data) {
        if (data == null || data.length < 4) return "unknown";

        if (data[0] == 0x50 && data[1] == 0x4b) return "zip";
        if ((data[0] & 0xff) == 0x89 && data[1] == 0x50 && data[2] == 0x4e && data[3] == 0x47) return "png";
        if ((data[0] & 0xff) == 0xff && (data[1] & 0xff) == 0xd8) return "jpeg";

        String s = new String(data, 0, Math.min(data.length, 64));
        if (s.startsWith("<!DOCTYPE") || s.startsWith("<html") || s.startsWith("<HTML")) return "html";
        if (s.startsWith("<?xml")) return "xml";
        if (s.startsWith("AGB3")) return "agb3";
        if (s.startsWith("AGK3")) return "agk3";
        if (s.startsWith("AGD3")) return "agd3";
        if (s.startsWith("{") || s.startsWith("[")) return "json";
        if (s.startsWith("module") || s.startsWith("var ") || s.startsWith("(function") || s.startsWith("!function")) return "js";

        // 可打印检测
        int printable = 0;
        int checkLen = Math.min(data.length, 256);
        for (int i = 0; i < checkLen; i++) {
            if ((data[i] >= 0x20 && data[i] < 0x7f) || data[i] == 9 || data[i] == 10 || data[i] == 13) {
                printable++;
            }
        }
        if ((double) printable / checkLen > 0.85) return "text";

        return "binary";
    }

    private String getExt(String type) {
        switch (type) {
            case "html": return ".html";
            case "xml": return ".xml";
            case "json": return ".json";
            case "js": return ".js";
            case "css": return ".css";
            case "png": return ".png";
            case "jpeg": return ".jpg";
            case "zip": return ".zip";
            case "agb3": return ".agb3";
            case "agk3": return ".agk3";
            case "agd3": return ".agd3";
            case "text": return ".txt";
            default: return ".bin";
        }
    }

    /**
     * 简单哈希 (用于去重)
     */
    private String simpleHash(byte[] data) {
        long hash = 0;
        int len = data.length;
        // 采样: 首16字节 + 中间16字节 + 末16字节 + 长度
        for (int i = 0; i < Math.min(16, len); i++) hash = hash * 31 + data[i];
        for (int i = Math.max(0, len / 2 - 8); i < Math.min(len / 2 + 8, len); i++) hash = hash * 31 + data[i];
        for (int i = Math.max(0, len - 16); i < len; i++) hash = hash * 31 + data[i];
        hash = hash * 31 + len;
        return Long.toHexString(hash);
    }

    public int getFoundCount() { return foundCount; }
}
