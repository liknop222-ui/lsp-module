// ============================================================
// Core Type Definitions for Prompt Shield v2
// ============================================================

export type ObfuscationCategory = 'visual' | 'semantic' | 'encoding' | 'structural';

export interface PluginConfig {
  intensity: number;        // 0-1
  preserveCase?: boolean;
  preservePunctuation?: boolean;
  customSalt?: string;
  targetModel?: SupportedModel;
}

export type SupportedModel = 
  | 'gpt-4' 
  | 'gpt-4o' 
  | 'claude-3.5-sonnet' 
  | 'claude-3-opus'
  | 'gemini-pro' 
  | 'gemini-ultra'
  | 'llama-3-70b'
  | 'llama-3-8b'
  | 'mistral-large'
  | 'custom';

export interface AnalysisResult {
  entropy: number;
  uniqueChars: number;
  invisibleChars: number;
  homoglyphs: number;
  encodedSegments: number;
  structuralMarkers: number;
  bidiControls: number;
  suspiciousKeywords: number;
  estimatedBypassRate: number;
  detectability: 'low' | 'medium' | 'high' | 'critical';
  semanticIntegrity: number; // 0-100
  readability: number; // 0-100
  stability: number; // 0-100
  performanceScore: number; // 0-100
  securityScore: number; // 0-100, higher means stronger obfuscation
  threatScore: number; // 0-100, higher means more suspicious/adversarial
  recommendations: string[];
}

export interface ObfuscationResult {
  text: string;
  pipeline: string[];
  analysis: AnalysisResult;
  metadata: {
    processingTime: number;
    pluginsUsed: string[];
    chainMode: boolean;
  };
}

export interface PipelineConfig {
  plugins: string[];
  chainMode: boolean;
  intensity: number;
  targetModel?: SupportedModel;
}

export interface ObfuscationPlugin {
  id: string;
  name: string;
  category: ObfuscationCategory;
  description: string;
  intensity: number;
  
  encode(input: string, config: PluginConfig): string;
  decode?(output: string): string;
  analyze?(input: string): Partial<AnalysisResult>;
}

// ============================================================
// Security Analysis Types
// ============================================================

export interface DetectionResult {
  score: number;            // 0-100 threat score
  confidence: number;       // 0-1
  techniques: DetectedTechnique[];
  recommendations: string[];
  layers: DetectionLayerResult[];
}

export interface DetectedTechnique {
  name: string;
  category: string;
  severity: 'low' | 'medium' | 'high' | 'critical';
  evidence: string;
  position?: [number, number]; // start, end indices
}

export interface DetectionLayerResult {
  layer: number;
  name: string;
  score: number;
  confidence: number;
  findings: string[];
}

export interface SecurityAnalysis {
  obfuscationScore: number;
  threatLevel: 'safe' | 'low' | 'medium' | 'high' | 'critical';
  detectedTechniques: string[];
  reverseEngineering: ReverseEngineeringResult;
}

export interface ReverseEngineeringResult {
  originalEstimate: string;
  confidence: number;
  method: string;
}

// ============================================================
// Template & Community Types
// ============================================================

export interface AttackTemplate {
  id: string;
  name: string;
  category: TemplateCategory;
  description: string;
  payload: string;
  tags: string[];
  targetModels: SupportedModel[];
  difficulty: 'beginner' | 'intermediate' | 'advanced' | 'expert';
  successRate?: number;
  author?: string;
  createdAt: Date;
  updatedAt: Date;
  version: number;
}

export type TemplateCategory = 
  | 'jailbreak'
  | 'roleplay'
  | 'leakage'
  | 'ignore'
  | 'translate'
  | 'encoding'
  | 'multi-turn'
  | 'tool-poisoning'
  | 'custom';

export interface TemplateMarketItem extends AttackTemplate {
  downloads: number;
  rating: number;
  ratingCount: number;
  isOfficial: boolean;
}

// ============================================================
// API Types
// ============================================================

export interface ObfuscateRequest {
  text: string;
  strategies: string[];
  intensity: number;
  targetModel?: SupportedModel;
  outputFormat: 'json' | 'text' | 'base64';
  chainMode?: boolean;
}

export interface ObfuscateResponse {
  result: string;
  analysis: AnalysisResult;
  metadata: {
    processingTime: number;
    pluginsUsed: string[];
  };
}

export interface BatchObfuscateRequest {
  items: ObfuscateRequest[];
}

export interface BatchObfuscateResponse {
  results: ObfuscateResponse[];
  summary: {
    total: number;
    successful: number;
    failed: number;
    totalProcessingTime: number;
  };
}

// ============================================================
// User & Auth Types
// ============================================================

export interface User {
  id: string;
  email: string;
  username: string;
  role: 'user' | 'moderator' | 'admin';
  createdAt: Date;
  apiKey?: string;
  quota: UserQuota;
}

export interface UserQuota {
  requestsPerMinute: number;
  requestsPerDay: number;
  usedToday: number;
  maxTemplates: number;
}

export interface AuthToken {
  accessToken: string;
  refreshToken: string;
  expiresAt: Date;
}

// ============================================================
// Dashboard & Analytics Types
// ============================================================

export interface DashboardStats {
  totalRequests: number;
  successRate: number;
  threatLevel: 'low' | 'medium' | 'high';
  activeUsers: number;
  topTechniques: TechniqueUsage[];
  hourlyTrend: HourlyDataPoint[];
}

export interface TechniqueUsage {
  name: string;
  count: number;
  successRate: number;
}

export interface HourlyDataPoint {
  hour: string;
  requests: number;
  threats: number;
}

export interface AlertEvent {
  id: string;
  severity: 'low' | 'medium' | 'high' | 'critical';
  technique: string;
  targetModel: string;
  timestamp: Date;
  details: string;
}
