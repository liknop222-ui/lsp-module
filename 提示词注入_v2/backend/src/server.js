// ============================================================
// Backend Server - Fastify + TypeScript
// ============================================================
import Fastify from 'fastify';
import cors from '@fastify/cors';
import jwt from '@fastify/jwt';
import swagger from '@fastify/swagger';
import swaggerUi from '@fastify/swagger-ui';
import { obfuscationRoutes } from './routes/obfuscation';
import { detectionRoutes } from './routes/detection';
import { templateRoutes } from './routes/templates';
import { authRoutes } from './routes/auth';
import { dashboardRoutes } from './routes/dashboard';
import { translationRoutes } from './routes/translation';
import { errorHandler } from './middleware/errorHandler';
import rateLimitPlugin from './plugins/rateLimit';
const app = Fastify({
    logger: {
        level: 'info',
        transport: {
            target: 'pino-pretty',
            options: {
                colorize: true
            }
        }
    }
});
async function buildServer() {
    // Register plugins
    await app.register(cors, {
        origin: true,
        credentials: true
    });
    await app.register(jwt, {
        secret: process.env.JWT_SECRET || 'prompt-shield-secret-key',
        cookie: {
            cookieName: 'token',
            signed: false
        }
    });
    await app.register(swagger, {
        openapi: {
            info: {
                title: 'Prompt Shield v2 API',
                description: 'Advanced AI Prompt Injection Defense Platform API',
                version: '2.0.0'
            },
            servers: [
                { url: 'http://localhost:3001' }
            ]
        }
    });
    await app.register(swaggerUi, {
        routePrefix: '/documentation'
    });
    await app.register(rateLimitPlugin);
    // Register routes
    await app.register(obfuscationRoutes, { prefix: '/api/v2' });
    await app.register(detectionRoutes, { prefix: '/api/v2' });
    await app.register(templateRoutes, { prefix: '/api/v2' });
    await app.register(authRoutes, { prefix: '/api/v2' });
    await app.register(dashboardRoutes, { prefix: '/api/v2' });
    await app.register(translationRoutes, { prefix: '/api/v2' });
    // Error handler
    app.setErrorHandler(errorHandler);
    // Health check
    app.get('/health', async () => {
        return { status: 'ok', version: '2.0.0' };
    });
    return app;
}
async function start() {
    try {
        await buildServer();
        const port = parseInt(process.env.PORT || '3001');
        await app.listen({ port, host: '0.0.0.0' });
        console.log(`🚀 Server running on http://localhost:${port}`);
        console.log(`📚 API docs at http://localhost:${port}/documentation`);
    }
    catch (err) {
        app.log.error(err);
        process.exit(1);
    }
}
start();
