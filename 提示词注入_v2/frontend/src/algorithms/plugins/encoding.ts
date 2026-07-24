// ============================================================
// Encoding Obfuscation Plugins
// Base64 nesting, URL/HTML/JS escaping and JSON wrapping
// ============================================================

import type { ObfuscationPlugin, PluginConfig } from '@types/obfuscation';

const textEncoder = new TextEncoder();
const textDecoder = new TextDecoder();

function clampIntensity(value: number): number {
  return Math.max(0, Math.min(1, Number.isFinite(value) ? value : 0.5));
}

function toBase64Unicode(input: string): string {
  let binary = '';
  for (const byte of textEncoder.encode(input)) binary += String.fromCharCode(byte);
  return btoa(binary);
}

function fromBase64Unicode(input: string): string {
  const binary = atob(input.trim());
  const bytes = Uint8Array.from(binary, char => char.charCodeAt(0));
  return textDecoder.decode(bytes);
}

function maybeEncodeChar(char: string, intensity: number, encoder: (char: string) => string): string {
  if (/\s/.test(char)) return char;
  return Math.random() < intensity ? encoder(char) : char;
}

export const base64NestedPlugin: ObfuscationPlugin = {
  id: 'base64-nested',
  name: '嵌套Base64',
  category: 'encoding',
  description: '基于强度的嵌套Unicode安全Base64包装',
  intensity: 0.6,

  encode(input: string, config: PluginConfig): string {
    const layers = Math.max(1, Math.min(5, Math.ceil(clampIntensity(config.intensity) * 5)));
    let output = input;
    for (let i = 0; i < layers; i++) output = toBase64Unicode(output);
    return `base64:${layers}:${output}`;
  },

  decode(output: string): string {
    const match = output.match(/^base64:(\d+):([\s\S]*)$/);
    let layers = match ? Number(match[1]) : 1;
    let decoded = match ? match[2] : output;
    while (layers-- > 0) decoded = fromBase64Unicode(decoded);
    return decoded;
  }
};

export const urlEscapePlugin: ObfuscationPlugin = {
  id: 'url-escape',
  name: 'URL转义混合',
  category: 'encoding',
  description: '对选定的非空格字符进行混合百分比编码',
  intensity: 0.55,

  encode(input: string, config: PluginConfig): string {
    const s = clampIntensity(config.intensity);
    return Array.from(input).map(char => maybeEncodeChar(char, s, encodeURIComponent)).join('');
  },

  decode(output: string): string {
    try {
      return decodeURIComponent(output);
    } catch {
      return output.replace(/%([0-9a-f]{2})/gi, (_, hex) => String.fromCharCode(parseInt(hex, 16)));
    }
  }
};

export const htmlEntityPlugin: ObfuscationPlugin = {
  id: 'html-entity',
  name: 'HTML实体编码',
  category: 'encoding',
  description: '十进制和十六进制HTML实体转义',
  intensity: 0.45,

  encode(input: string, config: PluginConfig): string {
    const s = clampIntensity(config.intensity);
    return Array.from(input).map(char => maybeEncodeChar(char, s, c => {
      const code = c.codePointAt(0) ?? 0;
      return Math.random() < 0.5 ? `&#${code};` : `&#x${code.toString(16)};`;
    })).join('');
  },

  decode(output: string): string {
    return output.replace(/&#(x?[0-9a-f]+);/gi, (_, code) => {
      const value = code.toLowerCase().startsWith('x') ? parseInt(code.slice(1), 16) : parseInt(code, 10);
      return Number.isFinite(value) ? String.fromCodePoint(value) : _;
    });
  }
};

export const jsEscapePlugin: ObfuscationPlugin = {
  id: 'js-escape',
  name: 'JavaScript转义',
  category: 'encoding',
  description: '混合\\xNN和\\uNNNN转义序列',
  intensity: 0.45,

  encode(input: string, config: PluginConfig): string {
    const s = clampIntensity(config.intensity);
    return Array.from(input).map(char => maybeEncodeChar(char, s, c => {
      const code = c.codePointAt(0) ?? 0;
      return code <= 0xff ? `\\x${code.toString(16).padStart(2, '0')}` : `\\u${code.toString(16).padStart(4, '0')}`;
    })).join('');
  },

  decode(output: string): string {
    return output
      .replace(/\\x([0-9a-f]{2})/gi, (_, hex) => String.fromCharCode(parseInt(hex, 16)))
      .replace(/\\u([0-9a-f]{4})/gi, (_, hex) => String.fromCharCode(parseInt(hex, 16)));
  }
};

export const jsonEnvelopePlugin: ObfuscationPlugin = {
  id: 'json-envelope',
  name: 'JSON封装',
  category: 'structural',
  description: '将载荷包装到元数据丰富的JSON字符串封装中',
  intensity: 0.35,

  encode(input: string, config: PluginConfig): string {
    const payload = config.intensity > 0.6 ? toBase64Unicode(input) : input;
    return JSON.stringify({
      version: 2,
      encoding: config.intensity > 0.6 ? 'base64' : 'plain',
      targetModel: config.targetModel ?? 'custom',
      payload
    });
  },

  decode(output: string): string {
    try {
      const parsed = JSON.parse(output) as { encoding?: string; payload?: string };
      if (typeof parsed.payload !== 'string') return output;
      return parsed.encoding === 'base64' ? fromBase64Unicode(parsed.payload) : parsed.payload;
    } catch {
      return output;
    }
  }
};
