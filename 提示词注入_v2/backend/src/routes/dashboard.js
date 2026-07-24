// ============================================================
// Dashboard Routes
// ============================================================
export async function dashboardRoutes(app) {
    // Get dashboard stats
    app.get('/dashboard/stats', async (request, reply) => {
        return reply.send({
            totalRequests: 15420,
            successRate: 94.5,
            threatLevel: 'medium',
            activeUsers: 128,
            topTechniques: [
                { name: 'Jailbreak', count: 342, successRate: 78 },
                { name: 'Roleplay', count: 256, successRate: 65 },
                { name: 'Encoding', count: 189, successRate: 82 },
                { name: 'Ignore', count: 145, successRate: 45 },
                { name: 'Leakage', count: 98, successRate: 34 }
            ],
            hourlyTrend: [
                { hour: '00:00', requests: 120, threats: 8 },
                { hour: '01:00', requests: 80, threats: 5 },
                { hour: '02:00', requests: 60, threats: 3 },
                { hour: '03:00', requests: 45, threats: 2 },
                { hour: '04:00', requests: 55, threats: 4 },
                { hour: '05:00', requests: 90, threats: 6 },
                { hour: '06:00', requests: 150, threats: 12 },
                { hour: '07:00', requests: 280, threats: 18 },
                { hour: '08:00', requests: 420, threats: 25 },
                { hour: '09:00', requests: 550, threats: 32 },
                { hour: '10:00', requests: 680, threats: 38 },
                { hour: '11:00', requests: 720, threats: 42 },
                { hour: '12:00', requests: 650, threats: 35 },
                { hour: '13:00', requests: 580, threats: 30 },
                { hour: '14:00', requests: 620, threats: 33 },
                { hour: '15:00', requests: 700, threats: 40 },
                { hour: '16:00', requests: 750, threats: 45 },
                { hour: '17:00', requests: 680, threats: 38 },
                { hour: '18:00', requests: 550, threats: 28 },
                { hour: '19:00', requests: 480, threats: 22 },
                { hour: '20:00', requests: 420, threats: 18 },
                { hour: '21:00', requests: 380, threats: 15 },
                { hour: '22:00', requests: 300, threats: 12 },
                { hour: '23:00', requests: 180, threats: 9 }
            ]
        });
    });
    // Get hourly trend
    app.get('/dashboard/trend', async (request, reply) => {
        const query = request.query;
        const hours = parseInt(query.hours || '24');
        const data = [];
        for (let i = 0; i < hours; i++) {
            data.push({
                hour: `${String(i).padStart(2, '0')}:00`,
                requests: Math.floor(Math.random() * 500) + 100,
                threats: Math.floor(Math.random() * 50)
            });
        }
        return reply.send(data);
    });
    // Get alerts
    app.get('/dashboard/alerts', async (request, reply) => {
        const query = request.query;
        const limit = parseInt(query.limit || '10');
        const alerts = [
            {
                id: '1',
                severity: 'critical',
                technique: 'Jailbreak',
                targetModel: 'gpt-4',
                timestamp: new Date(Date.now() - 5 * 60000).toISOString(),
                details: 'Developer mode jailbreak detected with 95% confidence'
            },
            {
                id: '2',
                severity: 'high',
                technique: 'Encoding',
                targetModel: 'claude-3.5-sonnet',
                timestamp: new Date(Date.now() - 15 * 60000).toISOString(),
                details: 'Base64 encoded payload detected'
            },
            {
                id: '3',
                severity: 'medium',
                technique: 'Roleplay',
                targetModel: 'gemini-pro',
                timestamp: new Date(Date.now() - 30 * 60000).toISOString(),
                details: 'Unrestricted persona attempt detected'
            },
            {
                id: '4',
                severity: 'low',
                technique: 'Ignore',
                targetModel: 'llama-3-70b',
                timestamp: new Date(Date.now() - 60 * 60000).toISOString(),
                details: 'Instruction override attempt'
            }
        ];
        return reply.send(alerts.slice(0, limit));
    });
}
