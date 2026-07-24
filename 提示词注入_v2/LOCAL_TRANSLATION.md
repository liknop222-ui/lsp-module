# 本地中英文翻译模型与降级链说明

## 当前实现

前端 `TranslationPanel` 与后端 `/api/v2/translate` 已实现多级降级：

1. MyMemory Free API
   - 免费，无需密钥。
   - 适合作为默认首选。
   - 存在速率与质量波动。

2. Local LibreTranslate / Argos
   - 默认地址：`http://127.0.0.1:5000/translate`
   - 可通过环境变量覆盖：`LIBRETRANSLATE_LOCAL_URL`
   - 可本地运行，离线可用。
   - 中文质量通常一般，但隐私和可控性好。

3. LibreTranslate Public API
   - 默认地址：`https://libretranslate.de/translate`
   - 可通过环境变量覆盖：`LIBRETRANSLATE_PUBLIC_URL`
   - 免费公共实例可能不稳定，适合降级备用。

4. Browser Translation API
   - 前端预留。
   - 依赖浏览器是否实现实验性翻译 API。

5. Transformers.js Local Model Hook
   - 前端预留。
   - 当前默认关闭，因为直接打包模型会显著增大体积。

6. Built-in Dictionary Fallback
   - 永远可用。
   - 只做关键词级翻译，保证链路不彻底失败。

## 推荐本地模型方案

### 方案 A：LibreTranslate / Argos Translate

优点：
- 安装简单。
- 自带 HTTP API。
- 支持离线。
- 适合快速接入当前项目。

缺点：
- 中文质量不如商业 API。
- 占用内存较高。

示例：

```bash
# Docker 方式
 docker run -ti --rm -p 5000:5000 libretranslate/libretranslate --load-only en,zh
```

然后项目后端会自动尝试：

```text
http://127.0.0.1:5000/translate
```

### 方案 B：Helsinki-NLP / OPUS-MT

推荐模型：

- `Helsinki-NLP/opus-mt-zh-en`
- `Helsinki-NLP/opus-mt-en-zh`

优点：
- 模型相对小。
- CPU 可运行。
- 适合固定中英互转。

缺点：
- 需要 Python / Transformers 或 ONNX Runtime 包装成服务。
- 中文质量中等。

### 方案 C：NLLB-200 distilled 600M

优点：
- 多语言覆盖强。
- 中文通常比 OPUS-MT 更稳。

缺点：
- 模型约 GB 级。
- 资源占用较高。
- 许可证为 CC-BY-NC，商业用途需谨慎。

### 方案 D：Transformers.js 浏览器本地推理

优点：
- 真正前端本地运行。
- 可离线。

缺点：
- 首次模型下载大。
- 移动端性能不稳定。
- 需要异步加载和缓存模型。

建议作为可选高级功能，而不是默认开启。

## 当前建议的生产降级顺序

```text
后端代理 MyMemory
  ↓
本地 LibreTranslate / Argos
  ↓
公共 LibreTranslate
  ↓
浏览器本地 Translation API
  ↓
Transformers.js 本地模型
  ↓
内置词典兜底
```

安全原因：
- API Key 不放前端。
- 前端默认走后端代理。
- 公共 API 失败后自动降级。
- 最后有本地词典兜底。
