// ============================================================
// Separator Obfuscation Plugin
// Whitespace and newline variants
// ============================================================

import type { ObfuscationPlugin, PluginConfig } from '@types/obfuscation';

export const separatorPlugin: ObfuscationPlugin = {
  id: 'separator',
  name: 'Separator Obfuscation',
  category: 'structural',
  description: 'Whitespace and newline character variants',
  intensity: 0.5,

  encode(input: string, config: PluginConfig): string {
    const s = config.intensity;
    const spaces = [' ', '  ', '\t', '\n', '\u00A0', '\u2000', '\u2001', '\u2002', '\u2003'];
    
    return input.replace(/ /g, () => {
      if (Math.random() < s) {
        return spaces[Math.floor(Math.random() * spaces.length)];
      }
      return ' ';
    });
  },

  decode(output: string): string {
    return output.replace(/[\s\u00A0\u2000-\u2003]+/g, ' ').trim();
  }
};