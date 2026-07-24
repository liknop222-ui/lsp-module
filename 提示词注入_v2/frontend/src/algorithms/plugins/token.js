// ============================================================
// Token Smuggling Plugin
// Exploit tokenizer boundaries
// ============================================================
export const tokenSmugglingPlugin = {
    id: 'token',
    name: '令牌走私',
    category: 'structural',
    description: '利用分词器边界和字节对编码',
    intensity: 0.5,
    encode(input, config) {
        const s = config.intensity;
        const words = input.split(' ');
        return words.map(word => {
            if (word.length > 2 && Math.random() < s) {
                const mid = Math.floor(word.length / 2);
                // Insert zero-width joiner to split tokenization
                return word.slice(0, mid) + '\u200D' + word.slice(mid);
            }
            return word;
        }).join(' ');
    },
    decode(output) {
        return output.replace(/\u200D/g, '');
    }
};
