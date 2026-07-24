// ============================================================
// Obfuscation Routes
// ============================================================
import { z } from 'zod';
import { analyzeText, processText } from '../core/simpleEngine.js';
const obfuscateSchema = z.object({
    text: z.string().min(1),
    strategies: z.array(z.string()),
    intensity: z.number().min(0).max(100),
    targetModel: z.string().optional(),
    outputFormat: z.enum(['json', 'text', 'base64']),
    chainMode: z.boolean().optional()
});
export async function obfuscationRoutes(app) {
    app.post('/obfuscate', async (request, reply) => {
        try {
            const body = obfuscateSchema.parse(request.body);
            const result = processText(body.text, body.strategies, body.intensity);
            return reply.send(result);
        }
        catch (error) {
            return reply.status(400).send({ error: 'Invalid request body' });
        }
    });
    app.post('/obfuscate/batch', async (request, reply) => {
        try {
            const body = z.object({
                items: z.array(obfuscateSchema)
            }).parse(request.body);
            const results = body.items.map((item) => processText(item.text, item.strategies, item.intensity));
            return reply.send({
                results,
                summary: {
                    total: results.length,
                    successful: results.length,
                    failed: 0,
                    totalProcessingTime: results.reduce((sum, r) => sum + r.metadata.processingTime, 0)
                }
            });
        }
        catch (error) {
            return reply.status(400).send({ error: 'Invalid request body' });
        }
    });
    app.post('/analyze', async (request, reply) => {
        try {
            const body = z.object({ text: z.string() }).parse(request.body);
            const start = performance.now();
            return reply.send({
                result: body.text,
                analysis: analyzeText(body.text),
                metadata: {
                    processingTime: performance.now() - start,
                    pluginsUsed: []
                }
            });
        }
        catch (error) {
            return reply.status(400).send({ error: 'Invalid request body' });
        }
    });
}
