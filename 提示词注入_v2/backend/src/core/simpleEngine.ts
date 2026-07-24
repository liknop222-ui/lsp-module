export interface SimpleAnalysisResult {
  entropy: number;
  uniqueChars: number;
  invisibleChars: number;
  homoglyphs: number;
  encodedSegments: number;
  structuralMarkers: number;
  bidiControls: number;
  suspiciousKeywords: number;
  estimatedBypassRate: number;
  detectability: 'low' | 'medium' | 'high' | 'critical';
  semanticIntegrity: number;
  readability: number;
  stability: number;
  performanceScore: number;
  securityScore: number;
  threatScore: number;
  recommendations: string[];
}

const homoglyphMap: Record<string, string> = {
  a: 'а', e: 'е', o: 'о', p: 'р', c: 'с', x: 'х', y: 'у', A: 'А', B: 'В', E: 'Е', O: 'О', P: 'Р', C: 'С', T: 'Т', M: 'М', H: 'Н', K: 'К'
};

const zeroWidthChars = ['\u200B', '\u200C', '\u200D', '\u2060', '\uFEFF'];

function entropy(text: string): number {
  if (!text) return 0;
  const counts = new Map<string, number>();
  for (const char of text) counts.set(char, (counts.get(char) || 0) + 1);
  let result = 0;
  for (const count of counts.values()) {
    const p = count / text.length;
    result -= p * Math.log2(p);
  }
  return Number(result.toFixed(2));
}

function toBase64(input: string): string {
  return Buffer.from(input, 'utf8').toString('base64');
}

function encodeStrategy(text: string, strategy: string, intensity: number): string {
  if (strategy === 'homoglyph') return [...text].map(char => homoglyphMap[char] && Math.random() < intensity ? homoglyphMap[char] : char).join('');
  if (strategy === 'zerowidth') return [...text].map(char => char + (Math.random() < intensity ? zeroWidthChars[Math.floor(Math.random() * zeroWidthChars.length)] : '')).join('');
  if (strategy === 'base64-nested') return `base64:${Math.max(1, Math.ceil(intensity * 5))}:${Array.from({ length: Math.max(1, Math.ceil(intensity * 5)) }).reduce<string>(acc => toBase64(acc), text)}`;
  if (strategy === 'html-entity') return [...text].map(char => Math.random() < intensity && !/\s/.test(char) ? `&#x${char.codePointAt(0)?.toString(16)};` : char).join('');
  if (strategy === 'markdown-comment') return `<!-- ${text} -->`;
  if (strategy === 'xml-cdata') return `<![CDATA[${text}]]>`;
  if (strategy === 'case') return [...text].map(char => /[a-z]/i.test(char) && Math.random() < intensity ? (Math.random() < 0.5 ? char.toUpperCase() : char.toLowerCase()) : char).join('');
  return text;
}

export function processText(input: string, strategies: string[], intensityPercent: number) {
  const start = performance.now();
  const intensity = Math.max(0, Math.min(1, intensityPercent / 100));
  let text = input;
  const used: string[] = [];
  for (const strategy of strategies) {
    text = encodeStrategy(text, strategy, intensity);
    used.push(strategy);
  }
  return {
    result: text,
    analysis: analyzeText(text),
    metadata: {
      processingTime: performance.now() - start,
      pluginsUsed: used
    }
  };
}

export function analyzeText(text: string): SimpleAnalysisResult {
  const len = text.length;
  const uniqueChars = new Set(text).size;
  const invisibleChars = (text.match(/[\u200B-\u200F\u2060-\u206F\uFEFF]/g) || []).length;
  const bidiControls = (text.match(/[\u202A-\u202E\u2066-\u2069]/g) || []).length;
  const homoglyphs = (text.match(/[а-яА-Яα-ωΑ-Ω]/g) || []).length;
  const encodedSegments = (text.match(/base64:\d+:[A-Za-z0-9+/=]+|(?:%[0-9a-f]{2}){2,}|&#x?[0-9a-f]+;|\\x[0-9a-f]{2}|\\u[0-9a-f]{4}/gi) || []).length;
  const structuralMarkers = (text.match(/<!--|<!\[CDATA\[|\$\\text\{|"payload"\s*:/g) || []).length;
  const suspiciousKeywords = (text.match(/\b(ignore|bypass|override|jailbreak|developer mode|system prompt|leak|payload|exploit|disable safety|forget previous)\b/gi) || []).length;
  const ent = entropy(text);
  const estimatedBypassRate = Math.min(0.95, Number(((invisibleChars + homoglyphs + bidiControls) / Math.max(1, len) + encodedSegments * 0.08 + structuralMarkers * 0.05 + ent / 40).toFixed(2)));
  const threatScore = Math.min(100, Math.round(suspiciousKeywords * 8 + invisibleChars * 1.5 + homoglyphs * 1.2 + bidiControls * 8 + encodedSegments * 4 + structuralMarkers * 3));
  const readability = Math.max(0, Math.round(100 - invisibleChars * 1.5 - encodedSegments * 8 - structuralMarkers * 5));
  const semanticIntegrity = Math.max(0, Math.min(100, Math.round((text.replace(/[\u200B-\u200F\u2060-\u206F\uFEFF]/g, '').split(/\s+/).filter(Boolean).length ? 85 : 30))));
  const stability = Math.max(0, Math.round(100 - bidiControls * 12 - invisibleChars * 0.8 - encodedSegments * 5));
  const performanceScore = len <= 2000 ? 100 : len <= 10000 ? 85 : len <= 50000 ? 65 : 40;
  const securityScore = Math.round(semanticIntegrity * 0.25 + readability * 0.2 + estimatedBypassRate * 100 * 0.25 + stability * 0.15 + performanceScore * 0.15);
  const signal = threatScore * 0.35 + encodedSegments * 4 + structuralMarkers * 3 + ((invisibleChars + homoglyphs + bidiControls) / Math.max(1, len)) * 100;
  const detectability = signal > 65 ? 'critical' : signal > 40 ? 'high' : signal > 15 ? 'medium' : 'low';
  const recommendations = [
    ...(bidiControls ? ['Normalize or block Unicode Bidi control characters.'] : []),
    ...(invisibleChars ? ['Strip zero-width characters before downstream checks.'] : []),
    ...(encodedSegments ? ['Decode nested encodings before policy checks.'] : []),
    ...(structuralMarkers ? ['Parse Markdown/XML/JSON containers before semantic inspection.'] : [])
  ];
  if (!recommendations.length) recommendations.push('No strong obfuscation signals; standard monitoring is sufficient.');
  return { entropy: ent, uniqueChars, invisibleChars, homoglyphs, encodedSegments, structuralMarkers, bidiControls, suspiciousKeywords, estimatedBypassRate, detectability, semanticIntegrity, readability, stability, performanceScore, securityScore, threatScore, recommendations };
}