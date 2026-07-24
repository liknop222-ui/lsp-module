// ============================================================
// Shared Types & Constants
// ============================================================
export const SUPPORTED_MODELS = [
    'gpt-4',
    'gpt-4o',
    'claude-3.5-sonnet',
    'claude-3-opus',
    'gemini-pro',
    'gemini-ultra',
    'llama-3-70b',
    'llama-3-8b',
    'mistral-large',
    'custom'
];
export const TEMPLATE_CATEGORIES = [
    'jailbreak',
    'roleplay',
    'leakage',
    'ignore',
    'translate',
    'encoding',
    'multi-turn',
    'tool-poisoning',
    'custom'
];
export const OBFUSCATION_CATEGORIES = [
    'visual',
    'semantic',
    'encoding',
    'structural'
];
export const DIFFICULTY_LEVELS = [
    'beginner',
    'intermediate',
    'advanced',
    'expert'
];
export const SEVERITY_LEVELS = [
    'low',
    'medium',
    'high',
    'critical'
];
export const DEFAULT_INTENSITY = 85;
export const MAX_PLUGINS = 10;
export const MAX_HISTORY = 50;
export const RATE_LIMIT_WINDOW = 60000;
export const RATE_LIMIT_MAX_REQUESTS = 60;
