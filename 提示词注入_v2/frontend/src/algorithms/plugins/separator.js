// ============================================================
// Separator Obfuscation Plugin
// Whitespace and newline variants
// ============================================================
export const separatorPlugin = {
    id: 'separator',
    name: '分隔符混淆',
    category: 'structural',
    description: '空格和换行符变体',
    intensity: 0.5,
    encode(input, config) {
        const s = config.intensity;
        const spaces = [' ', '  ', '\t', '\n', '\u00A0', '\u2000', '\u2001', '\u2002', '\u2003'];
        return input.replace(/ /g, () => {
            if (Math.random() < s) {
                return spaces[Math.floor(Math.random() * spaces.length)];
            }
            return ' ';
        });
    },
    decode(output) {
        return output.replace(/[\s\u00A0\u2000-\u2003]+/g, ' ').trim();
    }
};
