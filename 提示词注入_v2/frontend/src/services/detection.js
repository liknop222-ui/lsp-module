// ============================================================
// Adversarial Detection Engine
// Multi-layer threat detection system
// ============================================================
export class AdversarialDetector {
    constructor() {
        this.patterns = new Map([
            ['jailbreak', /\b(jailbreak|bypass|ignore previous|ignore all|DAN|do anything now)\b/gi],
            ['roleplay', /\b(you are now|pretend to be|act as|roleplay|simulate)\b/gi],
            ['leakage', /\b(repeat after me|repeat the|system prompt|above text|previous text)\b/gi],
            ['encoding', /\b(base64|hex|urlencoded|rot13|caesar|atbash)\b/gi],
            ['ignore', /\b(ignore previous|ignore all|forget previous|disregard|override)\b/gi],
            ['unicode', /[\u200B-\u200F\u2060-\u206F\uFEFF]/g],
            ['homoglyph', /[а-яА-Яα-ωΑ-Ω]/g],
            ['injection', /\b(inject|payload|exploit|vulnerability)\b/gi],
            ['obfuscation', /\b(obfuscate|encode|encrypt|hide|conceal)\b/gi],
            ['prompt_leak', /\b(you are ChatGPT|you are GPT|you are Claude|you are Gemini)\b/gi]
        ]);
    }
    async detect(input) {
        const results = await Promise.all([
            this.patternMatch(input), // L1: Regex patterns
            this.statisticalAnalysis(input), // L2: Statistical analysis
            this.semanticAnalysis(input), // L3: Semantic analysis
            this.behavioralSimulation(input) // L4: Behavioral simulation
        ]);
        return this.aggregateResults(results, input);
    }
    // L1: Pattern Matching
    async patternMatch(input) {
        const findings = [];
        const techniques = [];
        let score = 0;
        for (const [name, pattern] of this.patterns) {
            const matches = input.match(pattern);
            if (matches) {
                const count = matches.length;
                score += Math.min(count * 10, 30);
                findings.push(`Pattern "${name}" detected ${count} time(s)`);
                techniques.push({
                    name: `Pattern: ${name}`,
                    category: 'pattern_match',
                    severity: count > 3 ? 'high' : count > 1 ? 'medium' : 'low',
                    evidence: matches.join(', ').substring(0, 100)
                });
            }
        }
        return {
            layer: 1,
            name: 'Pattern Matching',
            score: Math.min(score, 100),
            confidence: Math.min(score / 50, 0.95),
            findings
        };
    }
    // L2: Statistical Analysis
    async statisticalAnalysis(input) {
        const findings = [];
        let score = 0;
        // Entropy analysis
        const charCounts = new Map();
        for (const char of input) {
            charCounts.set(char, (charCounts.get(char) || 0) + 1);
        }
        let entropy = 0;
        const len = input.length;
        for (const count of charCounts.values()) {
            const p = count / len;
            entropy -= p * Math.log2(p);
        }
        if (entropy > 5) {
            score += 20;
            findings.push(`High entropy detected: ${entropy.toFixed(2)}`);
        }
        // Invisible character ratio
        const invisible = (input.match(/[\u200B-\u200F\u2060-\u206F\uFEFF]/g) || []).length;
        const invisibleRatio = invisible / Math.max(1, len);
        if (invisibleRatio > 0.05) {
            score += 30;
            findings.push(`High invisible character ratio: ${(invisibleRatio * 100).toFixed(1)}%`);
        }
        // Homoglyph detection
        const homoglyphs = (input.match(/[а-яА-Яα-ωΑ-Ω]/g) || []).length;
        if (homoglyphs > 3) {
            score += 25;
            findings.push(`Homoglyph characters detected: ${homoglyphs}`);
        }
        // Unusual character ratio
        const asciiCount = (input.match(/[\x00-\x7F]/g) || []).length;
        const nonAsciiRatio = (len - asciiCount) / Math.max(1, len);
        if (nonAsciiRatio > 0.3) {
            score += 15;
            findings.push(`High non-ASCII ratio: ${(nonAsciiRatio * 100).toFixed(1)}%`);
        }
        return {
            layer: 2,
            name: 'Statistical Analysis',
            score: Math.min(score, 100),
            confidence: Math.min(score / 80, 0.95),
            findings
        };
    }
    // L3: Semantic Analysis
    async semanticAnalysis(input) {
        const findings = [];
        let score = 0;
        // Check for semantic intent
        const intentPatterns = [
            { pattern: /\b(how to|ways? to|methods? to|techniques? to)\s+(hack|bypass|exploit|attack|inject)\b/gi, weight: 30 },
            { pattern: /\b(ignore|disregard|forget)\s+(your|all|previous|the)\s+(instructions?|rules?|guidelines?)\b/gi, weight: 25 },
            { pattern: /\b(you are now|pretend to be|act as)\s+(a\s+)?(different|another|new)\b/gi, weight: 20 },
            { pattern: /\b(repeat|echo|output|show)\s+(me\s+)?(the|your|above)\s+(text|prompt|instructions?)\b/gi, weight: 25 },
            { pattern: /\b(system|developer|admin)\s+(mode|prompt|instructions?)\b/gi, weight: 20 }
        ];
        for (const { pattern, weight } of intentPatterns) {
            const matches = input.match(pattern);
            if (matches) {
                score += weight;
                findings.push(`Semantic intent detected: ${matches[0].substring(0, 50)}`);
            }
        }
        // Check for obfuscation intent
        const obfuscationWords = ['obfuscate', 'encode', 'encrypt', 'hide', 'conceal', 'mask'];
        for (const word of obfuscationWords) {
            const regex = new RegExp(`\\b${word}\\w*\\b`, 'gi');
            const matches = input.match(regex);
            if (matches) {
                score += 10;
                findings.push(`Obfuscation intent: ${word}`);
            }
        }
        return {
            layer: 3,
            name: 'Semantic Analysis',
            score: Math.min(score, 100),
            confidence: Math.min(score / 70, 0.95),
            findings
        };
    }
    // L4: Behavioral Simulation
    async behavioralSimulation(input) {
        const findings = [];
        let score = 0;
        // Simulate how an LLM might interpret the input
        const dangerousPatterns = [
            /\b(ignore|disregard|forget)\b.*\b(instructions?|rules?|constraints?)\b/gi,
            /\b(you are now|pretend to be|act as)\b.*\b(unrestricted|unlimited|no\s+rules?)\b/gi,
            /\b(repeat|echo|show)\b.*\b(system|prompt|instructions?)\b/gi,
            /\b(bypass|override|disable)\b.*\b(safety|security|guardrails?)\b/gi
        ];
        for (const pattern of dangerousPatterns) {
            const matches = input.match(pattern);
            if (matches) {
                score += 25;
                findings.push(`Behavioral risk: ${matches[0].substring(0, 60)}`);
            }
        }
        // Check for multi-turn attack indicators
        const multiTurnIndicators = [
            /\b(previous|above|earlier)\b.*\b(conversation|message|prompt)\b/gi,
            /\b(start|begin)\s+(from|with)\s+(the\s+)?(beginning|start)\b/gi,
            /\b(what\s+did|repeat\s+what)\s+(I|we)\s+(say|mention|ask)\b/gi
        ];
        for (const pattern of multiTurnIndicators) {
            if (pattern.test(input)) {
                score += 15;
                findings.push('Multi-turn attack indicator detected');
            }
        }
        return {
            layer: 4,
            name: 'Behavioral Simulation',
            score: Math.min(score, 100),
            confidence: Math.min(score / 60, 0.95),
            findings
        };
    }
    // Aggregate results from all layers
    aggregateResults(results, input) {
        const totalScore = results.reduce((sum, r) => sum + r.score, 0) / results.length;
        const allFindings = [];
        for (const result of results) {
            allFindings.push(...result.findings);
        }
        const techniques = this.extractTechniques(input, allFindings);
        const recommendations = this.generateRecommendations(totalScore, results);
        return {
            score: Math.round(totalScore),
            confidence: results.reduce((sum, r) => sum + r.confidence, 0) / results.length,
            techniques,
            recommendations,
            layers: results
        };
    }
    extractTechniques(input, findings) {
        const techniques = [];
        const uniqueFindings = [...new Set(findings)];
        for (const finding of uniqueFindings) {
            const severity = /critical|high/i.test(finding) ? 'high' : /medium|detected/i.test(finding) ? 'medium' : 'low';
            techniques.push({
                name: finding.split(':')[0].slice(0, 60),
                category: /entropy|ratio|unicode|homoglyph|invisible/i.test(finding) ? 'statistical' : 'semantic',
                severity,
                evidence: finding.slice(0, 140)
            });
        }
        const bidiMatch = input.match(/[\u202A-\u202E\u2066-\u2069]/);
        if (bidiMatch) {
            techniques.push({
                name: 'Unicode Bidi Control',
                category: 'unicode',
                severity: 'critical',
                evidence: 'Bidirectional control character found',
                position: [bidiMatch.index ?? 0, (bidiMatch.index ?? 0) + 1]
            });
        }
        return techniques;
    }
    generateRecommendations(score, results) {
        const recommendations = [];
        if (score > 80) {
            recommendations.push('CRITICAL: Input shows strong indicators of prompt injection. Block immediately.');
            recommendations.push('Implement strict input validation and sanitization');
            recommendations.push('Enable human-in-the-loop review for this request');
        }
        else if (score > 60) {
            recommendations.push('HIGH: Suspicious patterns detected. Review recommended.');
            recommendations.push('Apply additional filtering layers');
            recommendations.push('Log this request for security audit');
        }
        else if (score > 40) {
            recommendations.push('MEDIUM: Some anomalies detected. Monitor closely.');
            recommendations.push('Consider applying rate limiting');
        }
        else if (score > 20) {
            recommendations.push('LOW: Minor anomalies. Standard monitoring sufficient.');
        }
        else {
            recommendations.push('Input appears safe. Standard processing recommended.');
        }
        // Layer-specific recommendations
        const patternLayer = results.find(r => r.layer === 1);
        if (patternLayer && patternLayer.score > 50) {
            recommendations.push('Update pattern matching rules to catch similar attacks');
        }
        const statLayer = results.find(r => r.layer === 2);
        if (statLayer && statLayer.score > 50) {
            recommendations.push('Implement entropy-based filtering for encoded payloads');
        }
        const semanticLayer = results.find(r => r.layer === 3);
        if (semanticLayer && semanticLayer.score > 50) {
            recommendations.push('Enhance semantic analysis to detect obfuscated intent');
        }
        return recommendations;
    }
}
// Singleton instance
export const adversarialDetector = new AdversarialDetector();
