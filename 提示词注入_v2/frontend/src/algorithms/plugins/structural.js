// ============================================================
// Structural Obfuscation Plugins
// Markdown comments, LaTeX text, CDATA and ASCII frame wrapping
// ============================================================
function splitPayload(input, chunks) {
    const safeChunks = Math.max(1, chunks);
    const size = Math.max(1, Math.ceil(input.length / safeChunks));
    const parts = [];
    for (let i = 0; i < input.length; i += size)
        parts.push(input.slice(i, i + size));
    return parts;
}
export const markdownCommentPlugin = {
    id: 'markdown-comment',
    name: 'Markdown注释隐藏',
    category: 'structural',
    description: '将文本分割为Markdown可见/注释片段',
    intensity: 0.5,
    encode(input, config) {
        if (config.intensity < 0.35)
            return `[payload](${encodeURIComponent(input)})`;
        return splitPayload(input, Math.ceil(config.intensity * 6)).map((part, index) => {
            return index % 2 === 0 ? part : `<!-- ${part} -->`;
        }).join('');
    },
    decode(output) {
        return output
            .replace(/\[payload\]\(([^)]*)\)/g, (_, value) => decodeURIComponent(value))
            .replace(/<!--\s*([\s\S]*?)\s*-->/g, '$1');
    }
};
export const latexTextPlugin = {
    id: 'latex-text',
    name: 'LaTeX文本包装',
    category: 'structural',
    description: '将载荷嵌入LaTeX文本命令中',
    intensity: 0.4,
    encode(input) {
        return `$\\text{${input.replace(/[{}]/g, '')}}$`;
    },
    decode(output) {
        return output.replace(/^\$\\text\{([\s\S]*)\}\$$/, '$1');
    }
};
export const cdataPlugin = {
    id: 'xml-cdata',
    name: 'XML CDATA包装',
    category: 'structural',
    description: '将载荷包装在XML CDATA部分中',
    intensity: 0.3,
    encode(input) {
        return `<![CDATA[${input.replace(/\]\]>/g, ']]]]><![CDATA[>')}]]>`;
    },
    decode(output) {
        return output.replace(/<!\[CDATA\[([\s\S]*?)\]\]>/g, '$1').replace(/\]\]\]\]\><!\[CDATA\[>/g, ']]>');
    }
};
export const asciiFramePlugin = {
    id: 'ascii-frame',
    name: 'ASCII框架',
    category: 'structural',
    description: '将载荷放置在确定性ASCII艺术框架中',
    intensity: 0.25,
    encode(input) {
        const lines = input.split('\n');
        const width = Math.max(12, ...lines.map(line => line.length));
        const border = `+${'-'.repeat(width + 2)}+`;
        const body = lines.map(line => `| ${line.padEnd(width, ' ')} |`).join('\n');
        return `${border}\n${body}\n${border}`;
    },
    decode(output) {
        const lines = output.split('\n').filter(line => /^\|[\s\S]*\|$/.test(line));
        if (!lines.length)
            return output;
        return lines.map(line => line.slice(2, -2).trimEnd()).join('\n');
    }
};
