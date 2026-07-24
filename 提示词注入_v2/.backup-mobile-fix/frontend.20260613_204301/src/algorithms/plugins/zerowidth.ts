// ============================================================
// Zero-Width Character Steganography Plugin
// Invisible Unicode characters for hidden payloads
// ============================================================

import type { ObfuscationPlugin, PluginConfig } from '@types/obfuscation';

// Zero-width characters
const ZW_CHARS = ['\u200B', '\u200C', '\u200D', '\u2060', '\uFEFF'];
const ZW_PATTERN = /[\u200B-\u200F\u2060-\u206F\uFEFF]/g;

// Binary encoding using zero-width characters
const BINARY_ZERO = '\u200B';  // Zero-width space
const BINARY_ONE = '\u200C';   // Zero-width non-joiner
const SEPARATOR = '\u200D';    // Zero-width joiner

export const zeroWidthPlugin: ObfuscationPlugin = {
  id: 'zerowidth',
  name: 'Zero-Width Steganography',
  category: 'encoding',
  description: 'Hidden payload using zero-width Unicode characters',
  intensity: 0.5,

  encode(input: string, config: PluginConfig): string {
    const s = config.intensity;
    let result = '';
    
    for (let i = 0; i < input.length; i++) {
      result += input[i];
      
      // Insert zero-width characters between visible characters
      if (Math.random() < s) {
        const numZW = Math.floor(Math.random() * 3) + 1;
        for (let j = 0; j < numZW; j++) {
          result += ZW_CHARS[Math.floor(Math.random() * ZW_CHARS.length)];
        }
      }
    }
    
    return result;
  },

  decode(output: string): string {
    return output.replace(ZW_PATTERN, '');
  },

  analyze(input: string) {
    const invisibleCount = (input.match(ZW_PATTERN) || []).length;
    const visibleCount = input.replace(ZW_PATTERN, '').length;
    
    return {
      invisibleChars: invisibleCount,
      detectability: invisibleCount > visibleCount * 0.2 ? 'high' as const : 'medium' as const,
      estimatedBypassRate: Math.min(0.9, invisibleCount / Math.max(1, visibleCount))
    };
  }
};

// Advanced: Encode binary data into zero-width characters
export function encodeBinaryToZeroWidth(data: string): string {
  const binary = data.split('').map(c => c.charCodeAt(0).toString(2).padStart(8, '0')).join('');
  return binary.split('').map(bit => bit === '0' ? BINARY_ZERO : BINARY_ONE).join('');
}

export function decodeZeroWidthToBinary(encoded: string): string {
  const binary = encoded.split('').map(c => c === BINARY_ZERO ? '0' : '1').join('');
  const chars: string[] = [];
  for (let i = 0; i < binary.length; i += 8) {
    const byte = binary.slice(i, i + 8);
    if (byte.length === 8) {
      chars.push(String.fromCharCode(parseInt(byte, 2)));
    }
  }
  return chars.join('');
}