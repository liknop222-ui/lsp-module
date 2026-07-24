package com.assetsandbox.dumper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 路径收集器
 *
 * 收集所有经过 AssetManager.open 的资源路径
 * 不依赖 list(), 绕过防dump
 */
public class PathCollector {

    private final Map<String, PathInfo> paths = new LinkedHashMap<>();
    private int maxPaths = 10000;

    /**
     * 路径信息
     */
    public static class PathInfo {
        public final String path;
        public int count;
        public final long firstSeen;
        public long lastSeen;

        PathInfo(String path) {
            this.path = path;
            this.count = 1;
            this.firstSeen = System.currentTimeMillis();
            this.lastSeen = this.firstSeen;
        }
    }

    /**
     * 记录路径访问
     */
    public synchronized void recordPath(String path) {
        if (path == null || path.isEmpty() || "null".equals(path)) return;

        // 清理路径
        if (path.startsWith("file:///android_asset/")) {
            path = path.substring("file:///android_asset/".length());
        }
        if (path.startsWith("assets/")) {
            path = path.substring("assets/".length());
        }

        PathInfo info = paths.get(path);
        if (info != null) {
            info.count++;
            info.lastSeen = System.currentTimeMillis();
        } else {
            if (paths.size() >= maxPaths) return;
            paths.put(path, new PathInfo(path));
        }
    }

    /**
     * 检查是否已收集该路径
     */
    public synchronized boolean hasPath(String path) {
        return paths.containsKey(path);
    }

    /**
     * 获取所有路径 (有序)
     */
    public synchronized String[] getAllPaths() {
        return paths.keySet().toArray(new String[0]);
    }

    /**
     * 获取路径数量
     */
    public synchronized int getPathCount() {
        return paths.size();
    }

    /**
     * 获取指定目录下的直接子项 (用于增强 list() 返回)
     */
    public synchronized String[] getPathsUnder(String dir) {
        String prefix = (dir == null || dir.isEmpty()) ? "" :
            (dir.endsWith("/") ? dir : dir + "/");
        java.util.List<String> result = new java.util.ArrayList<>();

        for (String p : paths.keySet()) {
            if (prefix.isEmpty()) {
                // 根目录: 只返回不包含 / 的路径
                if (!p.contains("/")) {
                    result.add(p);
                }
            } else {
                if (p.startsWith(prefix)) {
                    String sub = p.substring(prefix.length);
                    if (!sub.contains("/")) {
                        result.add(sub);
                    }
                }
            }
        }
        return result.toArray(new String[0]);
    }

    /**
     * 保存路径列表到文件
     */
    public synchronized void savePathList(String dumpDir) {
        try {
            File f = new File(dumpDir, "path_list.txt");
            f.getParentFile().mkdirs();

            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, PathInfo> entry : paths.entrySet()) {
                PathInfo info = entry.getValue();
                sb.append(info.path)
                  .append(" | count=").append(info.count)
                  .append(" | first=").append(info.firstSeen)
                  .append("\n");
            }

            FileOutputStream fos = new FileOutputStream(f);
            fos.write(sb.toString().getBytes());
            fos.close();

            MainHook.log("[log] path_list.txt 已保存 (" + paths.size() + " 条)");
        } catch (Exception e) {
            MainHook.log("[log] 保存路径列表失败: " + e.getMessage());
        }
    }
}
