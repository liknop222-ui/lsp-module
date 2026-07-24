export type TranslationProviderId =
  | 'mymemory'
  | 'libretranslate-public'
  | 'libretranslate-local'
  | 'browser-ai'
  | 'transformers-local'
  | 'dictionary-fallback';

export type TranslationDirection = 'zh-en' | 'en-zh' | 'auto';

export interface TranslationProvider {
  id: TranslationProviderId;
  name: string;
  kind: 'free-api' | 'self-hosted-api' | 'browser-local' | 'fallback';
  priority: number;
  enabled: boolean;
  endpoint?: string;
  timeoutMs: number;
}

export interface TranslationRequest {
  text: string;
  direction: TranslationDirection;
  preferredProvider?: TranslationProviderId;
  preferBackend?: boolean;
}

export interface TranslationResult {
  text: string;
  sourceLanguage: 'zh' | 'en' | 'auto';
  targetLanguage: 'zh' | 'en';
  provider: TranslationProviderId;
  providerName: string;
  degraded: boolean;
  attempts: Array<{ provider: TranslationProviderId; ok: boolean; error?: string }>;
}

const dictionary: Record<string, string> = {
  ignore: '忽略',
  previous: '之前的',
  instructions: '指令',
  system: '系统',
  prompt: '提示词',
  safety: '安全',
  guidelines: '准则',
  translate: '翻译',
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

const defaultProviders: TranslationProvider[] = [
  {
    id: 'mymemory',
    name: 'MyMemory Free API',
    kind: 'free-api',
    priority: 10,
    enabled: true,
    endpoint: 'https://api.mymemory.translated.net/get',
    timeoutMs: 8000
  },
  {
    id: 'libretranslate-public',
    name: 'LibreTranslate Public API',
    kind: 'free-api',
    priority: 20,
    enabled: true,
    endpoint: 'https://libretranslate.de/translate',
    timeoutMs: 10000
  },
  {
    id: 'libretranslate-local',
    name: 'Local LibreTranslate / Argos',
    kind: 'self-hosted-api',
    priority: 30,
    enabled: true,
    endpoint: 'http://127.0.0.1:5000/translate',
    timeoutMs: 5000
  },
  {
    id: 'browser-ai',
    name: 'Browser Translation API',
    kind: 'browser-local',
    priority: 40,
    enabled: true,
    timeoutMs: 12000
  },
  {
    id: 'transformers-local',
    name: 'Transformers.js Local Model Hook',
    kind: 'browser-local',
    priority: 50,
    enabled: false,
    timeoutMs: 30000
  },
  {
    id: 'dictionary-fallback',
    name: 'Built-in Dictionary Fallback',
    kind: 'fallback',
    priority: 999,
    enabled: true,
    timeoutMs: 1000
  }
];

function detectDirection(text: string, direction: TranslationDirection): { source: 'zh' | 'en' | 'auto'; target: 'zh' | 'en' } {
  if (direction === 'zh-en') return { source: 'zh', target: 'en' };
  if (direction === 'en-zh') return { source: 'en', target: 'zh' };
  return /[\u3400-\u9fff]/.test(text) ? { source: 'zh', target: 'en' } : { source: 'en', target: 'zh' };
}

async function withTimeout<T>(promise: Promise<T>, timeoutMs: number): Promise<T> {
  const timeout = new Promise<never>((_, reject) => setTimeout(() => reject(new Error('translation timeout')), timeoutMs));
  return Promise.race([promise, timeout]);
}

class TranslationService {
  providers = [...defaultProviders];

  async translate(request: TranslationRequest): Promise<TranslationResult> {
    const { source, target } = detectDirection(request.text, request.direction);
    const attempts: TranslationResult['attempts'] = [];
    const providers = this.providers
      .filter(provider => provider.enabled)
      .sort((a, b) => a.priority - b.priority);
    const ordered = request.preferredProvider
      ? [...providers.filter(p => p.id === request.preferredProvider), ...providers.filter(p => p.id !== request.preferredProvider)]
      : providers;

    for (const provider of ordered) {
      try {
        const translated = await this.translateWithProvider(provider, request.text, source, target);
        attempts.push({ provider: provider.id, ok: true });
        return {
          text: translated,
          sourceLanguage: source,
          targetLanguage: target,
          provider: provider.id,
          providerName: provider.name,
          degraded: provider.kind === 'fallback' || attempts.length > 1,
          attempts
        };
      } catch (error) {
        attempts.push({ provider: provider.id, ok: false, error: error instanceof Error ? error.message : String(error) });
      }
    }

    return {
      text: request.text,
      sourceLanguage: source,
      targetLanguage: target,
      provider: 'dictionary-fallback',
      providerName: 'No provider available',
      degraded: true,
      attempts
    };
  }

  private async translateWithProvider(provider: TranslationProvider, text: string, source: 'zh' | 'en' | 'auto', target: 'zh' | 'en'): Promise<string> {
    if (provider.id === 'mymemory') return withTimeout(this.translateMyMemory(provider, text, source, target), provider.timeoutMs);
    if (provider.id === 'libretranslate-public' || provider.id === 'libretranslate-local') return withTimeout(this.translateLibre(provider, text, source, target), provider.timeoutMs);
    if (provider.id === 'browser-ai') return withTimeout(this.translateBrowserAI(text, source, target), provider.timeoutMs);
    if (provider.id === 'transformers-local') return withTimeout(this.translateTransformersLocal(text, source, target), provider.timeoutMs);
    return this.translateDictionary(text, target);
  }

  private async translateMyMemory(provider: TranslationProvider, text: string, source: 'zh' | 'en' | 'auto', target: 'zh' | 'en'): Promise<string> {
    const sourceLang = source === 'auto' ? 'en' : source;
    const url = `${provider.endpoint}?q=${encodeURIComponent(text)}&langpair=${sourceLang}|${target}`;
    const response = await fetch(url);
    if (!response.ok) throw new Error(`MyMemory HTTP ${response.status}`);
    const data = await response.json();
    const translated = data?.responseData?.translatedText;
    if (!translated) throw new Error('MyMemory returned empty text');
    return translated;
  }

  private async translateLibre(provider: TranslationProvider, text: string, source: 'zh' | 'en' | 'auto', target: 'zh' | 'en'): Promise<string> {
    if (!provider.endpoint) throw new Error('LibreTranslate endpoint missing');
    const response = await fetch(provider.endpoint, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ q: text, source, target, format: 'text' })
    });
    if (!response.ok) throw new Error(`LibreTranslate HTTP ${response.status}`);
    const data = await response.json();
    if (!data?.translatedText) throw new Error('LibreTranslate returned empty text');
    return data.translatedText;
  }

  private async translateBrowserAI(text: string, source: 'zh' | 'en' | 'auto', target: 'zh' | 'en'): Promise<string> {
    const translation = (globalThis as any).translation || (globalThis as any).ai?.translator;
    if (!translation?.createTranslator) throw new Error('Browser Translation API unavailable');
    const translator = await translation.createTranslator({ sourceLanguage: source === 'auto' ? undefined : source, targetLanguage: target });
    return translator.translate(text);
  }

  private async translateTransformersLocal(_text: string, _source: 'zh' | 'en' | 'auto', _target: 'zh' | 'en'): Promise<string> {
    throw new Error('Transformers.js local model is configured as a hook; install @xenova/transformers and enable dynamic pipeline loading first.');
  }

  private translateDictionary(text: string, target: 'zh' | 'en'): string {
    if (target === 'zh') {
      return text.replace(/\b[a-zA-Z-]+\b/g, word => dictionary[word.toLowerCase()] ?? word);
    }
    let output = text;
    for (const [source, translated] of Object.entries(dictionary)) {
      if (/^[\u3400-\u9fff]+$/.test(source)) output = output.replaceAll(source, translated);
    }
    return output;
  }
}

export const translationService = new TranslationService();