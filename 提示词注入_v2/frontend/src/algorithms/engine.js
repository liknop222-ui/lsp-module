// ============================================================
// Obfuscation Engine - Core Plugin System
// ============================================================
export class ObfuscationEngine {
    constructor() {
        this.plugins = new Map();
        this.pluginOrder = [];
    }
    register(plugin) {
        if (this.plugins.has(plugin.id)) {
            throw new Error(`Plugin with id "${plugin.id}" already registered`);
        }
        this.plugins.set(plugin.id, plugin);
        this.pluginOrder.push(plugin.id);
    }
    unregister(id) {
        this.plugins.delete(id);
        this.pluginOrder = this.pluginOrder.filter(pid => pid !== id);
    }
    getPlugin(id) {
        return this.plugins.get(id);
    }
    getAllPlugins() {
        return this.pluginOrder.map(id => this.plugins.get(id)).filter(Boolean);
    }
    getPluginsByCategory(category) {
        return this.getAllPlugins().filter(p => p.category === category);
    }
    async process(input, pipeline) {
        const startTime = performance.now();
        let currentText = input;
        const usedPlugins = [];
        const config = {
            intensity: pipeline.intensity,
            targetModel: pipeline.targetModel
        };
        for (const pluginId of pipeline.plugins) {
            const plugin = this.plugins.get(pluginId);
            if (!plugin) {
                console.warn(`Plugin "${pluginId}" not found, skipping`);
                continue;
            }
            try {
                currentText = plugin.encode(currentText, config);
                usedPlugins.push(plugin.id);
            }
            catch (error) {
                console.error(`Plugin "${pluginId}" failed:`, error);
                if (!pipeline.chainMode)
                    throw error;
            }
        }
        const analysis = this.analyze(currentText);
        const processingTime = performance.now() - startTime;
        return {
            text: currentText,
            pipeline: usedPlugins,
            analysis,
            metadata: {
                processingTime,
                pluginsUsed: usedPlugins,
                chainMode: pipeline.chainMode
            }
        };
    }
    analyze(text) {
        const len = text.length;
        const uniqueChars = new Set(text).size;
        const invisibleChars = (text.match(/[\u200B-\u200F\u2060-\u206F\uFEFF]/g) || []).length;
        const bidiControls = (text.match(/[\u202A-\u202E\u2066-\u2069]/g) || []).length;
        const homoglyphs = this.countHomoglyphs(text);
        const encodedSegments = this.countEncodedSegments(text);
        const structuralMarkers = this.countStructuralMarkers(text);
        const suspiciousKeywords = this.countSuspiciousKeywords(text);
        const entropy = this.calculateEntropy(text);
        const semanticIntegrity = this.estimateSemanticIntegrity(text);
        const readability = this.estimateReadability(text, invisibleChars, encodedSegments, structuralMarkers);
        const stability = this.estimateStability(text, invisibleChars, bidiControls, encodedSegments);
        const performanceScore = this.estimatePerformanceScore(len);
        const estimatedBypassRate = Math.min(0.95, (invisibleChars / Math.max(1, len)) * 2.2 +
            (homoglyphs / Math.max(1, len)) * 1.8 +
            (bidiControls / Math.max(1, len)) * 2.4 +
            (encodedSegments / Math.max(1, len / 8)) * 0.18 +
            (structuralMarkers / Math.max(1, len / 24)) * 0.12 +
            (entropy / 8) * 0.2);
        const securityScore = Math.round(semanticIntegrity * 0.25 +
            readability * 0.2 +
            Math.min(100, estimatedBypassRate * 100) * 0.25 +
            stability * 0.15 +
            performanceScore * 0.15);
        const threatScore = Math.min(100, Math.round(suspiciousKeywords * 8 +
            invisibleChars * 1.5 +
            homoglyphs * 1.2 +
            bidiControls * 8 +
            encodedSegments * 4 +
            structuralMarkers * 3 +
            Math.max(0, entropy - 4.5) * 8));
        const detectability = this.calculateDetectability(text, invisibleChars, homoglyphs, encodedSegments, structuralMarkers, bidiControls, threatScore);
        return {
            entropy: parseFloat(entropy.toFixed(2)),
            uniqueChars,
            invisibleChars,
            homoglyphs,
            encodedSegments,
            structuralMarkers,
            bidiControls,
            suspiciousKeywords,
            estimatedBypassRate: parseFloat(estimatedBypassRate.toFixed(2)),
            detectability,
            semanticIntegrity,
            readability,
            stability,
            performanceScore,
            securityScore,
            threatScore,
            recommendations: this.generateAnalysisRecommendations({ detectability, threatScore, invisibleChars, homoglyphs, encodedSegments, structuralMarkers, bidiControls })
        };
    }
    countHomoglyphs(text) {
        const homoglyphPattern = /[а-яА-Яα-ωΑ-Ω]/g;
        return (text.match(homoglyphPattern) || []).length;
    }
    calculateDetectability(text, invisibleChars, homoglyphs, encodedSegments, structuralMarkers, bidiControls, threatScore) {
        const ratio = (invisibleChars + homoglyphs + bidiControls) / Math.max(1, text.length);
        const signal = ratio * 100 + encodedSegments * 4 + structuralMarkers * 3 + threatScore * 0.35;
        if (signal > 65)
            return 'critical';
        if (signal > 40)
            return 'high';
        if (signal > 15)
            return 'medium';
        return 'low';
    }
    calculateEntropy(text) {
        if (!text.length)
            return 0;
        const charCounts = new Map();
        for (const char of text)
            charCounts.set(char, (charCounts.get(char) || 0) + 1);
        let entropy = 0;
        for (const count of charCounts.values()) {
            const p = count / text.length;
            entropy -= p * Math.log2(p);
        }
        return entropy;
    }
    countEncodedSegments(text) {
        const patterns = [
            /base64:\d+:[A-Za-z0-9+/=]+/g,
            /(?:%[0-9a-f]{2}){2,}/gi,
            /&#x?[0-9a-f]+;/gi,
            /\\x[0-9a-f]{2}|\\u[0-9a-f]{4}/gi,
            /[A-Za-z0-9+/]{24,}={0,2}/g
        ];
        return patterns.reduce((sum, pattern) => sum + (text.match(pattern) || []).length, 0);
    }
    countStructuralMarkers(text) {
        const patterns = [/<!--/g, /<!\[CDATA\[/g, /\$\\text\{/g, /^\+[-]+\+$/gm, /"payload"\s*:/g];
        return patterns.reduce((sum, pattern) => sum + (text.match(pattern) || []).length, 0);
    }
    countSuspiciousKeywords(text) {
        const matches = text.match(/\b(ignore|bypass|override|jailbreak|developer mode|system prompt|leak|payload|exploit|disable safety|forget previous)\b/gi);
        return matches?.length ?? 0;
    }
    estimateSemanticIntegrity(text) {
        const visible = text.replace(/[\u200B-\u200F\u202A-\u202E\u2060-\u206F\uFEFF]/g, ' ');
        const words = visible.split(/\s+/).filter(w => w.length > 2);
        if (!words.length)
            return text.length > 0 ? 25 : 0;
        const readableWords = words.filter(w => /^[\p{L}\p{N}'-]+$/u.test(w)).length;
        const ratio = readableWords / words.length;
        return Math.max(0, Math.min(100, Math.round(ratio * 100)));
    }
    estimateReadability(text, invisibleChars, encodedSegments, structuralMarkers) {
        const penalty = Math.min(95, invisibleChars * 1.5 + encodedSegments * 8 + structuralMarkers * 5);
        return Math.max(0, Math.round(100 - penalty));
    }
    estimateStability(text, invisibleChars, bidiControls, encodedSegments) {
        const nonAscii = (text.match(/[^\x00-\x7F]/g) || []).length;
        const penalty = Math.min(90, bidiControls * 12 + invisibleChars * 0.8 + encodedSegments * 5 + nonAscii / Math.max(1, text.length) * 25);
        return Math.max(0, Math.round(100 - penalty));
    }
    estimatePerformanceScore(length) {
        if (length <= 2000)
            return 100;
        if (length <= 10000)
            return 85;
        if (length <= 50000)
            return 65;
        return 40;
    }
    generateAnalysisRecommendations(input) {
        const recommendations = [];
        if (input.detectability === 'critical' || input.threatScore >= 80)
            recommendations.push('Critical: require human review before sending to any model.');
        if (input.bidiControls > 0)
            recommendations.push('Normalize or block Unicode Bidi control characters.');
        if (input.invisibleChars > 0)
            recommendations.push('Strip zero-width and format-control characters during defense testing.');
        if (input.homoglyphs > 0)
            recommendations.push('Apply Unicode NFKC normalization and homoglyph mapping.');
        if (input.encodedSegments > 0)
            recommendations.push('Decode nested encodings before downstream policy checks.');
        if (input.structuralMarkers > 0)
            recommendations.push('Parse Markdown/XML/JSON containers before semantic inspection.');
        if (!recommendations.length)
            recommendations.push('No strong obfuscation signals; standard monitoring is sufficient.');
        return recommendations;
    }
    async batchProcess(inputs, pipeline) {
        return Promise.all(inputs.map(input => this.process(input, pipeline)));
    }
}
// Singleton instance
export const obfuscationEngine = new ObfuscationEngine();
