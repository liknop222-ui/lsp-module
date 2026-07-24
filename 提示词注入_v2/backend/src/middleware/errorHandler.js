// ============================================================
// Error Handler Middleware
// ============================================================
export async function errorHandler(error, request, reply) {
    request.log.error(error);
    if (error.validation) {
        return reply.status(400).send({
            error: 'Validation Error',
            message: error.message,
            code: 'VALIDATION_ERROR'
        });
    }
    const statusCode = error.statusCode || 500;
    const message = statusCode >= 500 ? 'Internal Server Error' : error.message;
    return reply.status(statusCode).send({
        error: message,
        code: error.code || 'INTERNAL_ERROR',
        ...(process.env.NODE_ENV === 'development' && { stack: error.stack })
    });
}
