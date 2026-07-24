// ============================================================
// Rate Limit Plugin
// ============================================================

import type { FastifyInstance, FastifyRequest, FastifyReply } from 'fastify'
import fp from 'fastify-plugin'

interface RateLimitStore {
  [key: string]: {
    count: number
    resetTime: number
  }
}

const store: RateLimitStore = {}
const WINDOW_MS = 60000 // 1 minute
const MAX_REQUESTS = 60 // 60 requests per minute

async function rateLimitPlugin(app: FastifyInstance) {
  app.addHook('onRequest', async (request: FastifyRequest, reply: FastifyReply) => {
    const key = request.ip || 'unknown'
    const now = Date.now()

    // Clean up expired entries
    if (store[key] && store[key].resetTime < now) {
      delete store[key]
    }

    // Initialize or update rate limit
    if (!store[key]) {
      store[key] = {
        count: 1,
        resetTime: now + WINDOW_MS
      }
    } else {
      store[key].count++
    }

    // Check rate limit
    if (store[key].count > MAX_REQUESTS) {
      reply.header('Retry-After', Math.ceil((store[key].resetTime - now) / 1000))
      return reply.status(429).send({
        error: 'Too Many Requests',
        message: `Rate limit exceeded. Try again in ${Math.ceil((store[key].resetTime - now) / 1000)} seconds`,
        code: 'RATE_LIMIT_EXCEEDED'
      })
    }

    // Set rate limit headers
    reply.header('X-RateLimit-Limit', MAX_REQUESTS)
    reply.header('X-RateLimit-Remaining', Math.max(0, MAX_REQUESTS - store[key].count))
    reply.header('X-RateLimit-Reset', store[key].resetTime)
  })
}

export default fp(rateLimitPlugin, { name: 'rate-limit' })