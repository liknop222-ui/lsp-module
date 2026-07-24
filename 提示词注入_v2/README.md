# Prompt Shield v2

Advanced AI Prompt Injection Defense Platform

## Features

- **Multi-layer Obfuscation**: 8+ obfuscation algorithms (visual, semantic, encoding, structural)
- **Adversarial Detection**: 4-layer threat detection system
- **Template Library**: Pre-built attack templates with difficulty ratings
- **Real-time Analysis**: Entropy, bypass rate, and semantic integrity scoring
- **Security Dashboard**: Live threat monitoring and analytics
- **API**: RESTful API with rate limiting and JWT authentication

## Architecture

```
v2/
├── frontend/          # Vue 3 + TypeScript + Pinia
│   ├── src/
│   │   ├── algorithms/   # Obfuscation engine & plugins
│   │   ├── components/   # Vue components
│   │   ├── services/     # API & detection services
│   │   ├── stores/       # Pinia state management
│   │   └── types/        # TypeScript type definitions
│   └── index.html
├── backend/           # Fastify + TypeScript
│   └── src/
│       ├── routes/       # API routes
│       ├── middleware/   # Error handling
│       └── plugins/     # Rate limiting
└── shared/            # Shared types & utilities
```

## Quick Start

```bash
# Install dependencies
npm install

# Start development server (frontend)
npm run dev

# Start backend server
npm run server:dev

# Build for production
npm run build
```

## API Endpoints

### Obfuscation
- `POST /api/v2/obfuscate` - Obfuscate text
- `POST /api/v2/obfuscate/batch` - Batch obfuscation
- `POST /api/v2/analyze` - Analyze text

### Detection
- `POST /api/v2/detect` - Detect threats

### Templates
- `GET /api/v2/templates` - List templates
- `POST /api/v2/templates` - Create template
- `PUT /api/v2/templates/:id` - Update template
- `DELETE /api/v2/templates/:id` - Delete template

### Auth
- `POST /api/v2/auth/register` - Register
- `POST /api/v2/auth/login` - Login
- `GET /api/v2/auth/me` - Get current user

### Dashboard
- `GET /api/v2/dashboard/stats` - Get stats
- `GET /api/v2/dashboard/trend` - Get hourly trend
- `GET /api/v2/dashboard/alerts` - Get alerts

## License

MIT