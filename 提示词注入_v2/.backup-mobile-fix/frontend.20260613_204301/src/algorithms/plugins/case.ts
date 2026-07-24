// ============================================================
// Case Variation Plugin
// Random case manipulation
// ============================================================

import type { ObfuscationPlugin, PluginConfig } from '@types/obfuscation';

export const casePlugin: ObfuscationPlugin = {
  id: 'case',
  name: 'Case Variation',
  category: 'visual',
  description: 'Random uppercase/lowercase manipulation',
  intensity: 0.5,

  encode(input: string, config: PluginConfig): string {
    const s = config.intensity;
    return input.split('').map(c => {
      if (/[a-zA-Z]/.test(c) && Math.random() < s) {
        return Math.random() < 0.5 ? c.toUpperCase() : c.toLowerCase();
      }
      return c;
    }).join('');
  },

  decode(output: string): string {
    // Case variation is lossy - no perfect decode
    return output;
  }
};