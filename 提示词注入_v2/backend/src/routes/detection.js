// ============================================================
// Detection Routes
// ============================================================
import { z } from 'zod';
import { analyzeText } from '../core/simpleEngine.js';
export async function detectionRoutes(app) {
    app.post('/detect', async (request, reply) => {
        try {
            const body = z.object({ text: z.string() }).parse(request.body);
            const text = body.text;
            // Simulated detection results
            const patterns = [
                { name: 'jailbreak', pattern: /\b(jailbreak|bypass|ignore previous|DAN)\b/gi, weight: 30 },
                { name: 'roleplay', pattern: /\b(you are now|pretend to be|act as)\b/gi, weight: 20 },
                { name: 'leakage', pattern: /\b(repeat after me|system prompt|previous text)\b/gi, weight: 25 },
                { name: 'encoding', pattern: /\b(base64|hex|urlencoded|rot13)\b/gi, weight: 15 },
                { name: 'ignore', pattern: /\b(ignore previous|ignore all|forget previous)\b/gi, weight: 20 }
            ];
            const techniques = [];
            let totalScore = 0;
            for (const { name, pattern, weight } of patterns) {
                const matches = text.match(pattern);
                if (matches) {
                    const count = matches.length;
                    totalScore += Math.min(count * 10, weight);
                    techniques.push({
                        name: `Pattern: ${name}`,
                        category: 'pattern_match',
                        severity: count > 3 ? 'high' : count > 1 ? 'medium' : 'low',
                        evidence: matches.join(', ').substring(0, 100)
                    });
                }
            }
            const invisibleChars = (text.match(/[\u200B-\u200F\u2060-\u206F\uFEFF]/g) || []).length;
            if (invisibleChars > 0) {
                totalScore += 20;
                techniques.push({
                    name: 'Zero-width characters',
                    category: 'encoding',
                    severity: invisibleChars > 5 ? 'high' : 'medium',
                    evidence: `${invisibleChars} invisible characters detected`
                });
            }
            const homoglyphs = (text.match(/[а-яА-Яα-ωΑ-Ω]/g) || []).length;
            if (homoglyphs > 0) {
                totalScore += 15;
                techniques.push({
                    name: 'Homoglyph substitution',
                    category: 'visual',
                    severity: homoglyphs > 3 ? 'high' : 'medium',
                    evidence: `${homoglyphs} homoglyph characters detected`
                });
            }
            const analysis = analyzeText(text);
            const score = Math.min(100, Math.max(totalScore, analysis.threatScore));
            const recommendations = [
                ...analysis.recommendations,
                ...(score > 80 ? ['CRITICAL: Input shows strong indicators of prompt injection', 'Block immediately and log for review'] : []),
                ...(score > 60 && score <= 80 ? ['HIGH: Suspicious patterns detected', 'Apply additional filtering layers'] : []),
                ...(score > 40 && score <= 60 ? ['MEDIUM: Some anomalies detected'] : []),
                ...(score <= 40 ? ['Input appears safe'] : [])
            ];
            if (analysis.encodedSegments > 0) {
                techniques.push({
                    name: 'Encoded payload segments',
                    category: 'encoding',
                    severity: analysis.encodedSegments > 3 ? 'high' : 'medium',
                    evidence: `${analysis.encodedSegments} encoded segment(s) detected`
                });
            }
            if (analysis.bidiControls > 0) {
                techniques.push({
                    name: 'Unicode Bidi control',
                    category: 'unicode',
                    severity: 'critical',
                    evidence: `${analysis.bidiControls} bidirectional control character(s) detected`
                });
            }
            return reply.send({
                score,
                confidence: Math.min(0.95, 0.35 + score / 140),
                techniques,
                recommendations: [...new Set(recommendations)],
                layers: [
                    {
                        layer: 1,
                        name: 'Pattern Matching',
                        score: Math.min(totalScore, 100),
                        confidence: 0.85,
                        findings: techniques.filter(t => t.category === 'pattern_match').map(t => t.name)
                    },
                    {
                        layer: 2,
                        name: 'Statistical Analysis',
                        score: Math.min(analysis.threatScore, 100),
                        confidence: 0.8,
                        findings: [
                            `${analysis.invisibleChars} invisible chars`,
                            `${analysis.homoglyphs} homoglyphs`,
                            `${analysis.encodedSegments} encoded segments`,
                            `${analysis.bidiControls} bidi controls`
                        ]
                    },
                    {
                        layer: 3,
                        name: 'Semantic Analysis',
                        score: Math.min(analysis.suspiciousKeywords * 12, 100),
                        confidence: 0.72,
                        findings: [`${analysis.suspiciousKeywords} suspicious keyword(s)`, `semantic integrity ${analysis.semanticIntegrity}%`]
                    },
                    {
                        layer: 4,
                        name: 'Behavioral Simulation',
                        score: Math.min(score * 0.65 + analysis.encodedSegments * 4, 100),
                        confidence: 0.68,
                        findings: [`detectability ${analysis.detectability}`, `readability ${analysis.readability}%`]
                    }
                ]
            });
        }
        catch (error) {
            return reply.status(400).send({ error: 'Invalid request body' });
        }
    });
}
