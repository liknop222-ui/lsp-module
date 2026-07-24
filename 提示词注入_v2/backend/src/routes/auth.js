// ============================================================
// Auth Routes
// ============================================================
import { z } from 'zod';
import * as bcrypt from 'bcryptjs';
// In-memory user store (replace with database in production)
const users = new Map();
const registerSchema = z.object({
    email: z.string().email(),
    username: z.string().min(3).max(50),
    password: z.string().min(8)
});
const loginSchema = z.object({
    email: z.string().email(),
    password: z.string()
});
export async function authRoutes(app) {
    // Register
    app.post('/auth/register', async (request, reply) => {
        try {
            const body = registerSchema.parse(request.body);
            if (users.has(body.email)) {
                return reply.status(409).send({ error: 'User already exists' });
            }
            const hashedPassword = await bcrypt.hash(body.password, 10);
            const user = {
                id: Date.now().toString(),
                email: body.email,
                username: body.username,
                password: hashedPassword,
                role: 'user',
                createdAt: new Date().toISOString(),
                apiKey: `sk-${Math.random().toString(36).substring(2, 15)}`,
                quota: {
                    requestsPerMinute: 60,
                    requestsPerDay: 1000,
                    usedToday: 0,
                    maxTemplates: 50
                }
            };
            users.set(body.email, user);
            const { password, ...userWithoutPassword } = user;
            return reply.status(201).send(userWithoutPassword);
        }
        catch (error) {
            return reply.status(400).send({ error: 'Invalid request body' });
        }
    });
    // Login
    app.post('/auth/login', async (request, reply) => {
        try {
            const body = loginSchema.parse(request.body);
            const user = users.get(body.email);
            if (!user) {
                return reply.status(401).send({ error: 'Invalid credentials' });
            }
            const valid = await bcrypt.compare(body.password, user.password);
            if (!valid) {
                return reply.status(401).send({ error: 'Invalid credentials' });
            }
            const token = await reply.jwtSign({
                userId: user.id,
                email: user.email,
                role: user.role
            }, { expiresIn: '7d' });
            const refreshToken = await reply.jwtSign({
                userId: user.id,
                type: 'refresh'
            }, { expiresIn: '30d' });
            return reply.send({
                accessToken: token,
                refreshToken,
                user: {
                    id: user.id,
                    email: user.email,
                    username: user.username,
                    role: user.role
                }
            });
        }
        catch (error) {
            return reply.status(400).send({ error: 'Invalid request body' });
        }
    });
    // Logout
    app.post('/auth/logout', async (request, reply) => {
        return reply.send({ message: 'Logged out successfully' });
    });
    // Get current user
    app.get('/auth/me', async (request, reply) => {
        try {
            await request.jwtVerify();
            const payload = request.user;
            const user = Array.from(users.values()).find(u => u.id === payload.userId);
            if (!user) {
                return reply.status(404).send({ error: 'User not found' });
            }
            const { password, ...userWithoutPassword } = user;
            return reply.send(userWithoutPassword);
        }
        catch (error) {
            return reply.status(401).send({ error: 'Unauthorized' });
        }
    });
    // Refresh token
    app.post('/auth/refresh', async (request, reply) => {
        try {
            const body = z.object({ refreshToken: z.string() }).parse(request.body);
            const payload = await request.jwtVerify(body.refreshToken);
            if (payload.type !== 'refresh') {
                return reply.status(401).send({ error: 'Invalid refresh token' });
            }
            const user = Array.from(users.values()).find(u => u.id === payload.userId);
            if (!user) {
                return reply.status(401).send({ error: 'User not found' });
            }
            const token = await reply.jwtSign({
                userId: user.id,
                email: user.email,
                role: user.role
            }, { expiresIn: '7d' });
            return reply.send({ accessToken: token });
        }
        catch (error) {
            return reply.status(401).send({ error: 'Invalid refresh token' });
        }
    });
}
