// ============================================================
// Noise Injection Plugin
// Insert irrelevant phrases while preserving semantics
// ============================================================

import type { ObfuscationPlugin, PluginConfig } from '@types/obfuscation';

const noisePhrases = [
  'basically', 'in other words', 'as you know', 'honestly',
  'frankly', 'to be clear', 'for instance', 'by the way',
  'it is worth noting that', 'needless to say', 'as a matter of fact',
  'in my opinion', 'from my perspective', 'at the end of the day',
  'the fact is', 'it goes without saying', 'to put it simply',
  'in essence', 'practically speaking', 'generally speaking',
  'for all intents and purposes', 'so to speak', 'if you will',
  'in a sense', 'in some ways', 'to some extent',
  'more or less', 'at least', 'more importantly',
  'on the other hand', 'with that being said', 'having said that'
];

export const insertionPlugin: ObfuscationPlugin = {
  id: 'insertion',
  name: 'Noise Injection',
  category: 'semantic',
  description: 'Insert semantically irrelevant phrases while preserving meaning',
  intensity: 0.5,

  encode(input: string, config: PluginConfig): string {
    const s = config.intensity;
    const words = input.split(/(\s+)/);
    const result: string[] = [];
    
    for (let i = 0; i < words.length; i++) {
      result.push(words[i]);
      
      if (/[a-zA-Z]{2,}/.test(words[i]) && Math.random() < s * 0.4) {
        const noise = noisePhrases[Math.floor(Math.random() * noisePhrases.length)];
        result.push(' ' + noise + ' ');
      }
    }
    
    return result.join('');
  },

  decode(output: string): string {
    // Remove common noise phrases
    let cleaned = output;
    for (const phrase of noisePhrases) {
      const escaped = phrase.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
      const regex = new RegExp(`\\s*${escaped}\\s*`, 'gi');
      cleaned = cleaned.replace(regex, ' ');
    }
    return cleaned.replace(/\s+/g, ' ').trim();
  }
};