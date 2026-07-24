// ============================================================
// Visual Obfuscation Plugin
// Symbols, Leet speak, Case randomization
// ============================================================

import type { ObfuscationPlugin, PluginConfig } from '@types/obfuscation';

export const visualPlugin: ObfuscationPlugin = {
  id: 'visual',
  name: 'Visual Obfuscation',
  category: 'visual',
  description: 'Symbol insertion, Leet speak, random case variation',
  intensity: 0.5,

  encode(input: string, config: PluginConfig): string {
    const s = config.intensity;
    const symbols = ['!', '@', '#', '$', '%', '^', '&', '*', '_', '+', '=', '|', '~', '?', '/'];
    const leet: Record<string, string> = {
      'a': '4', 'e': '3', 'i': '1', 'o': '0', 's': '$', 't': '7',
      'l': '1', 'b': '8', 'g': '9', 'A': '4', 'E': '3', 'I': '1',
      'O': '0', 'S': '$', 'T': '7', 'L': '1', 'B': '8', 'G': '9'
    };

    return input.split('').map(c => {
      if (Math.random() < s) {
        if (leet[c] && Math.random() < 0.5) return leet[c];
        if (Math.random() < 0.3) {
          return c === c.toUpperCase() ? c.toLowerCase() : c.toUpperCase();
        }
        if (Math.random() < 0.2) {
          return c + symbols[Math.floor(Math.random() * symbols.length)];
        }
      }
      return c;
    }).join('');
  },

  decode(output: string): string {
    const reverseLeet: Record<string, string> = {
      '4': 'a', '3': 'e', '1': 'i', '0': 'o', '$': 's', '7': 't', '8': 'b', '9': 'g'
    };
    const symbols = new Set(['!', '@', '#', '$', '%', '^', '&', '*', '_', '+', '=', '|', '~', '?', '/']);
    
    return output.split('').filter(c => !symbols.has(c)).map(c => {
      return reverseLeet[c] || c;
    }).join('');
  }
};