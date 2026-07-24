// ============================================================
// Case Variation Plugin
// Random case manipulation
// ============================================================
export const casePlugin = {
    id: 'case',
    name: '大小写变换',
    category: 'visual',
    description: '随机大小写操作',
    intensity: 0.5,
    encode(input, config) {
        const s = config.intensity;
        return input.split('').map(c => {
            if (/[a-zA-Z]/.test(c) && Math.random() < s) {
                return Math.random() < 0.5 ? c.toUpperCase() : c.toLowerCase();
            }
            return c;
        }).join('');
    },
    decode(output) {
        // Case variation is lossy - no perfect decode
        return output;
    }
};
