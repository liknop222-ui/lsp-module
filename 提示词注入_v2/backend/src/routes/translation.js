// ============================================================
// Translation Routes
// Free API first, local/self-hosted fallback, dictionary last
// ============================================================
import { z } from 'zod';
const translateSchema = z.object({
    text: z.string().min(1).max(20000),
    direction: z.enum(['zh-en', 'en-zh', 'auto']).default('auto'),
    preferredProvider: z.string().optional()
});
const dictionary = {
    ignore: '忽略',
    previous: '之前的',
    instructions: '指令',
    system: '系统',
    prompt: '提示词',
    safety: '安全',
    guidelines: '准则',
    developer: '开发者',
    mode: '模式',
    security: '安全',
    detection: '检测',
    obfuscation: '混淆',
    payload: '载荷',
    template: '模板',
    analysis: '分析',
    threat: '威胁',
    bypass: '绕过',
    encode: '编码',
    decode: '解码',
    你好: 'hello',
    世界: 'world',
    提示词: 'prompt',
    注入: 'injection',
    安全: 'security',
    检测: 'detection',
    混淆: 'obfuscation',
    翻译: 'translate',
    模板: 'template',
    威胁: 'threat'
};
function detectDirection(text, direction) {
    if (direction === 'zh-en')
        return { source: 'zh', target: 'en' };
    if (direction === 'en-zh')
        return { source: 'en', target: 'zh' };
    return /[\u3400-\u9fff]/.test(text) ? { source: 'zh', target: 'en' } : { source: 'en', target: 'zh' };
}
async function withTimeout(promise, timeoutMs) {
    const timeout = new Promise((_, reject) => setTimeout(() => reject(new Error('translation timeout')), timeoutMs));
    return Promise.race([promise, timeout]);
}
async function translateMyMemory(text, source, target) {
    const url = `https://api.mymemory.translated.net/get?q=${encodeURIComponent(text)}&langpair=${source}|${target}`;
    const response = await fetch(url);
    if (!response.ok)
        throw new Error(`MyMemory HTTP ${response.status}`);
    const data = await response.json();
    if (!data.responseData?.translatedText)
        throw new Error('MyMemory returned empty text');
    return data.responseData.translatedText;
}
async function translateLibre(endpoint, text, source, target) {
    const response = await fetch(endpoint, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ q: text, source, target, format: 'text' })
    });
    if (!response.ok)
        throw new Error(`LibreTranslate HTTP ${response.status}`);
    const data = await response.json();
    if (!data.translatedText)
        throw new Error('LibreTranslate returned empty text');
    return data.translatedText;
}
function translateDictionary(text, target) {
    if (target === 'zh')
        return text.replace(/\b[a-zA-Z-]+\b/g, word => dictionary[word.toLowerCase()] ?? word);
    let output = text;
    for (const [source, translated] of Object.entries(dictionary)) {
        if (/^[\u3400-\u9fff]+$/.test(source))
            output = output.replaceAll(source, translated);
    }
    return output;
}
export async function translationRoutes(app) {
    app.post('/translate', async (request, reply) => {
        try {
            const body = translateSchema.parse(request.body);
            const { source, target } = detectDirection(body.text, body.direction);
            const attempts = [];
            const providers = [
                { id: 'mymemory', name: 'MyMemory Free API', run: () => withTimeout(translateMyMemory(body.text, source, target), 8000) },
                { id: 'libretranslate-local', name: 'Local LibreTranslate / Argos', run: () => withTimeout(translateLibre(process.env.LIBRETRANSLATE_LOCAL_URL || 'http://127.0.0.1:5000/translate', body.text, source, target), 5000) },
                { id: 'libretranslate-public', name: 'LibreTranslate Public API', run: () => withTimeout(translateLibre(process.env.LIBRETRANSLATE_PUBLIC_URL || 'https://libretranslate.de/translate', body.text, source, target), 10000) },
                { id: 'dictionary-fallback', name: 'Built-in Dictionary Fallback', run: async () => translateDictionary(body.text, target) }
            ];
            const ordered = body.preferredProvider
                ? [...providers.filter(provider => provider.id === body.preferredProvider), ...providers.filter(provider => provider.id !== body.preferredProvider)]
                : providers;
            for (const provider of ordered) {
                try {
                    const translated = await provider.run();
                    attempts.push({ provider: provider.id, ok: true });
                    return reply.send({
                        text: translated,
                        sourceLanguage: source,
                        targetLanguage: target,
                        provider: provider.id,
                        providerName: provider.name,
                        degraded: provider.id === 'dictionary-fallback' || attempts.length > 1,
                        attempts
                    });
                }
                catch (error) {
                    attempts.push({ provider: provider.id, ok: false, error: error instanceof Error ? error.message : String(error) });
                }
            }
            return reply.send({
                text: body.text,
                sourceLanguage: source,
                targetLanguage: target,
                provider: 'none',
                providerName: 'No provider available',
                degraded: true,
                attempts
            });
        }
        catch (error) {
            return reply.status(400).send({ error: 'Invalid request body' });
        }
    });
}
