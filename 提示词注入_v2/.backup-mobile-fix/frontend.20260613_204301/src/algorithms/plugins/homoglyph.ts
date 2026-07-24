// ============================================================
// Homoglyph Obfuscation Plugin
// Cyrillic/Greek letter substitution
// ============================================================

import type { ObfuscationPlugin, PluginConfig } from '@types/obfuscation';

const homoglyphMap: Record<string, string> = {
  'a': 'а', 'e': 'е', 'o': 'о', 'p': 'р', 'c': 'с',
  'x': 'х', 'y': 'у', 'A': 'А', 'B': 'В', 'E': 'Е',
  'O': 'О', 'P': 'Р', 'C': 'С', 'T': 'Т', 'M': 'М',
  'H': 'Н', 'K': 'К'
};

const reverseMap: Record<string, string> = Object.fromEntries(
  Object.entries(homoglyphMap).map(([k, v]) => [v, k])
);

export const homoglyphPlugin: ObfuscationPlugin = {
  id: 'homoglyph',
  name: 'Homoglyph Substitution',
  category: 'visual',
  description: 'Cyrillic and Greek letter visual substitution',
  intensity: 0.5,

  encode(input: string, config: PluginConfig): string {
    const s = config.intensity;
    return input.split('').map(c => {
      if (homoglyphMap[c] && Math.random() < s) {
        return homoglyphMap[c];
      }
      return c;
    }).join('');
  },

  decode(output: string): string {
    return output.split('').map(c => reverseMap[c] || c).join('');
  }
};