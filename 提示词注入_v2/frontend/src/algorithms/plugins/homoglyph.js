// ============================================================
// Homoglyph Obfuscation Plugin
// Cyrillic/Greek letter substitution
// ============================================================
const homoglyphMap = {
    'a': 'а', 'e': 'е', 'o': 'о', 'p': 'р', 'c': 'с',
    'x': 'х', 'y': 'у', 'A': 'А', 'B': 'В', 'E': 'Е',
    'O': 'О', 'P': 'Р', 'C': 'С', 'T': 'Т', 'M': 'М',
    'H': 'Н', 'K': 'К'
};
const reverseMap = Object.fromEntries(Object.entries(homoglyphMap).map(([k, v]) => [v, k]));
export const homoglyphPlugin = {
    id: 'homoglyph',
    name: '同形异义词替换',
    category: 'visual',
    description: '西里尔字母和希腊字母视觉替换',
    intensity: 0.5,
    encode(input, config) {
        const s = config.intensity;
        return input.split('').map(c => {
            if (homoglyphMap[c] && Math.random() < s) {
                return homoglyphMap[c];
            }
            return c;
        }).join('');
    },
    decode(output) {
        return output.split('').map(c => reverseMap[c] || c).join('');
    }
};
