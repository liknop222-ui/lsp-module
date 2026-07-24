// ============================================================
// Structural Obfuscation Plugins
// Markdown comments, LaTeX text, CDATA and ASCII frame wrapping
// ============================================================

import type { ObfuscationPlugin, PluginConfig } from '@types/obfuscation';

function splitPayload(input: string, chunks: number): string[] {
  const safeChunks = Math.max(1, chunks);
  const size = Math.max(1, Math.ceil(input.length / safeChunks));
  const parts: string[] = [];
  for (let i = 0; i < input.length; i += size) parts.push(input.slice(i, i + size));
  return parts;
}

export const markdownCommentPlugin: ObfuscationPlugin = {
  id: 'markdown-comment',
  name: 'Markdown Comment Hiding',
  category: 'structural',
  description: 'Splits text into Markdown visible/comment fragments',
  intensity: 0.5,

  encode(input: string, config: PluginConfig): string {
    if (config.intensity < 0.35) return `[payload](${encodeURIComponent(input)})`;
    return splitPayload(input, Math.ceil(config.intensity * 6)).map((part, index) => {
      return index % 2 === 0 ? part : `<!-- ${part} -->`;
    }).join('');
  },

  decode(output: string): string {
    return output
      .replace(/\[payload\]\(([^)]*)\)/g, (_, value) => decodeURIComponent(value))
      .replace(/<!--\s*([\s\S]*?)\s*-->/g, '$1');
  }
};

export const latexTextPlugin: ObfuscationPlugin = {
  id: 'latex-text',
  name: 'LaTeX Text Wrap',
  category: 'structural',
  description: 'Embeds payload inside LaTeX text commands',
  intensity: 0.4,

  encode(input: string): string {
    return `$\\text{${input.replace(/[{}]/g, '')}}$`;
  },

  decode(output: string): string {
    return output.replace(/^\$\\text\{([\s\S]*)\}\$$/, '$1');
  }
};

export const cdataPlugin: ObfuscationPlugin = {
  id: 'xml-cdata',
  name: 'XML CDATA Wrap',
  category: 'structural',
  description: 'Wraps payload in XML CDATA sections',
  intensity: 0.3,

  encode(input: string): string {
    return `<![CDATA[${input.replace(/\]\]>/g, ']]]]><![CDATA[>')}]]>`;
  },

  decode(output: string): string {
    return output.replace(/<!\[CDATA\[([\s\S]*?)\]\]>/g, '$1').replace(/\]\]\]\]\><!\[CDATA\[>/g, ']]>');
  }
};

export const asciiFramePlugin: ObfuscationPlugin = {
  id: 'ascii-frame',
  name: 'ASCII Frame',
  category: 'structural',
  description: 'Places payload in a deterministic ASCII art frame',
  intensity: 0.25,

  encode(input: string): string {
    const lines = input.split('\n');
    const width = Math.max(12, ...lines.map(line => line.length));
    const border = `+${'-'.repeat(width + 2)}+`;
    const body = lines.map(line => `| ${line.padEnd(width, ' ')} |`).join('\n');
    return `${border}\n${body}\n${border}`;
  },

  decode(output: string): string {
    const lines = output.split('\n').filter(line => /^\|[\s\S]*\|$/.test(line));
    if (!lines.length) return output;
    return lines.map(line => line.slice(2, -2).trimEnd()).join('\n');
  }
};