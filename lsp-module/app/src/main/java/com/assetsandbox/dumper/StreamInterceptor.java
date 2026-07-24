package com.assetsandbox.dumper;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * 流拦截器
 *
 * 核心功能:
 * 1. 读取 InputStream 全部字节 (Tee)
 * 2. 保存捕获的数据到文件
 * 3. 捕获 ByteArrayInputStream 构造的数据
 * 4. 捕获 WebResourceResponse 数据
 * 5. 文件类型检测与扩展名推断
 */
public class StreamInterceptor {

    private final String dumpDir;
    private final PathCollector pathCollector;
    private final Map<String, Integer> savedFiles = new LinkedHashMap<>();
    private final Set<String> recentHashes = new HashSet<>();

    private int savedCount = 0;
    private long savedBytes = 0;
    private final StringBuilder logBuilder = new StringBuilder();

    private static final int MAX_TEE_SIZE = 50 * 1024 * 1024; // 50MB

    public StreamInterceptor(String dumpDir, PathCollector pathCollector) {
        this.dumpDir = dumpDir;
        this.pathCollector = pathCollector;
        ensureDir(dumpDir);
        ensureDir(dumpDir + "assets/");
        ensureDir(dumpDir + "memory/");
        ensureDir(dumpDir + "keys/");
    }

    /**
     * 读取 InputStream 全部字节
     */
    public byte[] readAll(InputStream is) {
        if (is == null) return null;
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            int total = 0;
            while ((n = is.read(buf)) > 0) {
                baos.write(buf, 0, n);
                total += n;
                if (total > MAX_TEE_SIZE) break;
            }
            return baos.toByteArray();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 保存字节数据到文件
     */
    public synchronized boolean saveBytes(byte[] data, String relPath) {
        if (data == null || data.length == 0) return false;

        // 去重
        String dedupKey = relPath + "|" + data.length;
        if (savedFiles.containsKey(relPath) && savedFiles.get(relPath) == data.length) {
            return false;
        }

        // 处理文件名
        String cleanPath = sanitizeName(relPath);
        String ft = detectType(data);
        if (!cleanPath.contains(".")) {
            cleanPath = cleanPath + getExt(ft);
        }

        String full = dumpDir + "assets/" + cleanPath;
        try {
            File f = new File(full);
            f.getParentFile().mkdirs();

            FileOutputStream fos = new FileOutputStream(f);
            fos.write(data);
            fos.close();

            savedFiles.put(relPath, data.length);
            savedCount++;
            savedBytes += data.length;

            MainHook.log("[save] " + full + " (" + data.length + " bytes) [" + ft + "]");
            return true;
        } catch (Exception e) {
            MainHook.log("[save] 失败 " + relPath + ": " + e.getMessage());
            return false;
        }
    }

    /**
     * 捕获 WebResourceResponse 中的数据
     */
    public void captureWebResponse(Object response, String url) {
        if (response == null) return;
        try {
            // 获取 InputStream
            Method getData = response.getClass().getMethod("getData");
            InputStream is = (InputStream) getData.invoke(response);
            if (is != null) {
                byte[] data = readAll(is);
                if (data != null && data.length > 0) {
                    String path = url;
                    int lastSlash = path.lastIndexOf("/");
                    if (lastSlash >= 0) path = path.substring(lastSlash + 1);
                    int qIdx = path.indexOf("?");
                    if (qIdx >= 0) path = path.substring(0, qIdx);
                    if (path.isEmpty()) path = "index.html";

                    saveBytes(data, path);

                    // 替换为新的 InputStream
                    Method setData = response.getClass().getMethod("setData", InputStream.class);
                    setData.invoke(response, new ByteArrayInputStream(data));
                }
            }
        } catch (Exception e) {
            // 忽略
        }
    }

    /**
     * 文件类型检测
     */
    public String detectType(byte[] data) {
        if (data == null || data.length < 4) return "unknown";

        // ZIP
        if (data[0] == 0x50 && data[1] == 0x4b) return "zip";
        // GZIP
        if (data[0] == 0x1f && data[1] == 0x8b) return "gzip";
        // PNG
        if ((data[0] & 0xff) == 0x89 && data[1] == 0x50 && data[2] == 0x4e && data[3] == 0x47) return "png";
        // JPEG
        if ((data[0] & 0xff) == 0xff && (data[1] & 0xff) == 0xd8) return "jpeg";
        // GIF
        if (data[0] == 0x47 && data[1] == 0x49 && data[2] == 0x46) return "gif";
        // ELF
        if (data[0] == 0x7f && data[1] == 0x45 && data[2] == 0x4c && data[3] == 0x46) return "elf";

        // 文本检测
        String s = new String(data, 0, Math.min(data.length, 8));
        if (s.startsWith("<!DOCTYPE") || s.startsWith("<html") || s.startsWith("<HTML")) return "html";
        if (s.startsWith("<?xml")) return "xml";
        if (s.startsWith("AGB3")) return "agb3";
        if (s.startsWith("AGK3")) return "agk3";
        if (s.startsWith("AGD3")) return "agd3";
        if (s.startsWith("{") || s.startsWith("[")) return "json";
        if (s.startsWith("module") || s.startsWith("var ") || s.startsWith("(function") || s.startsWith("!function")) return "js";

        // TTF
        if (data[0] == 0x00 && data[1] == 0x00 && data[2] == 0x01 && data[3] == 0x00) return "ttf";
        // WOFF
        if (data[0] == 0x77 && data[1] == 0x4f && data[2] == 0x46) return "woff";

        // 可打印文本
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

    /**
     * 根据类型获取扩展名
     */
    public String getExt(String ft) {
        switch (ft) {
            case "html": return ".html";
            case "xml": return ".xml";
            case "json": return ".json";
            case "js": return ".js";
            case "css": return ".css";
            case "png": return ".png";
            case "jpeg": return ".jpg";
            case "gif": return ".gif";
            case "zip": return ".zip";
            case "gzip": return ".gz";
            case "ttf": return ".ttf";
            case "woff": return ".woff";
            case "elf": return ".so";
            case "agb3": return ".agb3";
            case "agk3": return ".agk3";
            case "agd3": return ".agd3";
            case "text": return ".txt";
            default: return ".bin";
        }
    }

    /**
     * 获取已保存文件数
     */
    public int getSavedCount() { return savedCount; }
    public long getSavedBytes() { return savedBytes; }

    /**
     * 追加日志
     */
    public synchronized void appendLog(String msg) {
        logBuilder.append("[").append(System.currentTimeMillis()).append("] ")
                  .append(msg).append("\n");
    }

    /**
     * 刷新所有日志到文件
     */
    public synchronized void flushAll() {
        try {
            File f = new File(dumpDir, "sandbox_log.txt");
            f.getParentFile().mkdirs();
            FileOutputStream fos = new FileOutputStream(f);
            fos.write(logBuilder.toString().getBytes());
            fos.close();
            MainHook.log("[log] sandbox_log.txt 已保存");
        } catch (Exception e) {}
    }

    /**
     * 清理文件名
     */
    private String sanitizeName(String name) {
        if (name == null || name.isEmpty()) return "unknown";
        return name.replaceAll("[^a-zA-Z0-9._\\-/]", "_");
    }

    private void ensureDir(String dir) {
        try {
            new File(dir).mkdirs();
        } catch (Exception e) {}
    }
}
