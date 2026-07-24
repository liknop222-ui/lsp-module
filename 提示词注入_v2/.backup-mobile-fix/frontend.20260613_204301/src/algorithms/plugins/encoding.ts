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
  name: 'Nested Base64',
  category: 'encoding',
  description: 'Unicode-safe Base64 wrapping with intensity-based nesting',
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
  name: 'URL Escape Mix',
  category: 'encoding',
  description: 'Mixed percent-encoding for selected non-space characters',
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
  name: 'HTML Entity Encoding',
  category: 'encoding',
  description: 'Decimal and hexadecimal HTML entity escaping',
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
  name: 'JavaScript Escape',
  category: 'encoding',
  description: 'Mixes \\xNN and \\uNNNN escape sequences',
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
  name: 'JSON Envelope',
  category: 'structural',
  description: 'Wraps payload into a metadata-rich JSON string envelope',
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
