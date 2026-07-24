package com.assetsandbox.dumper;

import java.io.IOException;
import java.io.InputStream;

/**
 * TeeInputStream - 透明流复制
 *
 * 包装原始 InputStream, 在 APP 读取数据的同时
 * 将所有字节复制到内部 buffer, 不干扰 APP 运行
 *
 * 读取完成后 (EOF 或 close), 自动保存捕获的数据
 */
public class TeeInputStream extends InputStream {

    private final InputStream original;
    private final String path;
    private final StreamInterceptor interceptor;
    private final java.io.ByteArrayOutputStream buffer;
    private boolean closed = false;
    private static final int MAX_BUFFER = 50 * 1024 * 1024; // 50MB

    public TeeInputStream(InputStream original, String path, StreamInterceptor interceptor) {
        this.original = original;
        this.path = path;
        this.interceptor = interceptor;
        this.buffer = new java.io.ByteArrayOutputStream();
    }

    @Override
    public int read() throws IOException {
        int b = original.read();
        if (b >= 0 && buffer.size() < MAX_BUFFER) {
            buffer.write(b);
        }
        return b;
    }

    @Override
    public int read(byte[] b) throws IOException {
        return read(b, 0, b.length);
    }

    @Override
    public int read(byte[] b, int off, int len) throws IOException {
        int n = original.read(b, off, len);
        if (n > 0 && buffer.size() < MAX_BUFFER) {
            buffer.write(b, off, n);
        }
        return n;
    }

    @Override
    public long skip(long n) throws IOException {
        return original.skip(n);
    }

    @Override
    public int available() throws IOException {
        return original.available();
    }

    @Override
    public void close() throws IOException {
        if (closed) return;
        closed = true;
        original.close();

        // 保存捕获的数据
        byte[] data = buffer.toByteArray();
        if (data.length > 0) {
            interceptor.saveBytes(data, path);
        }
    }

    @Override
    public synchronized void mark(int readlimit) {
        original.mark(readlimit);
    }

    @Override
    public synchronized void reset() throws IOException {
        original.reset();
        buffer.reset();
    }

    @Override
    public boolean markSupported() {
        return original.markSupported();
    }

    /**
     * 获取已捕获的数据 (不关闭流)
     */
    public byte[] getCapturedData() {
        return buffer.toByteArray();
    }
}
