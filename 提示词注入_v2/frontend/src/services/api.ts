// ============================================================
// API Service - Backend communication layer
// ============================================================

import axios, { AxiosInstance, AxiosError } from 'axios';
import type { ObfuscateRequest, ObfuscateResponse, BatchObfuscateRequest, BatchObfuscateResponse, DetectionResult } from '@types/obfuscation';
import type { TranslationDirection, TranslationProviderId, TranslationResult } from './translation';

class ApiService {
  private client: AxiosInstance;
  private baseURL: string;

  constructor() {
    this.baseURL = import.meta.env.VITE_API_URL || '/api';
    
    this.client = axios.create({
      baseURL: this.baseURL,
      timeout: 30000,
      headers: {
        'Content-Type': 'application/json'
      }
    });

    // Request interceptor
    this.client.interceptors.request.use(
      (config) => {
        const token = localStorage.getItem('auth_token');
        if (token) {
          config.headers.Authorization = `Bearer ${token}`;
        }
        return config;
      },
      (error) => Promise.reject(error)
    );

    // Response interceptor
    this.client.interceptors.response.use(
      (response) => response,
      (error: AxiosError) => {
        if (error.response?.status === 401) {
          localStorage.removeItem('auth_token');
          window.location.href = '/login';
        }
        return Promise.reject(error);
      }
    );
  }

  // Obfuscation endpoints
  async obfuscate(request: ObfuscateRequest): Promise<ObfuscateResponse> {
    const response = await this.client.post<ObfuscateResponse>('/v2/obfuscate', request);
    return response.data;
  }

  async batchObfuscate(request: BatchObfuscateRequest): Promise<BatchObfuscateResponse> {
    const response = await this.client.post<BatchObfuscateResponse>('/v2/obfuscate/batch', request);
    return response.data;
  }

  // Detection endpoints
  async detectThreat(text: string): Promise<DetectionResult> {
    const response = await this.client.post<DetectionResult>('/v2/detect', { text });
    return response.data;
  }

  async analyzeText(text: string): Promise<ObfuscateResponse> {
    const response = await this.client.post<ObfuscateResponse>('/v2/analyze', { text });
    return response.data;
  }

  async translateText(text: string, direction: TranslationDirection = 'auto', preferredProvider?: TranslationProviderId): Promise<TranslationResult> {
    const response = await this.client.post<TranslationResult>('/v2/translate', { text, direction, preferredProvider });
    return response.data;
  }

  // Template endpoints
  async getTemplates(category?: string) {
    const params = category ? { category } : {};
    const response = await this.client.get('/v2/templates', { params });
    return response.data;
  }

  async getTemplate(id: string) {
    const response = await this.client.get(`/v2/templates/${id}`);
    return response.data;
  }

  async createTemplate(template: any) {
    const response = await this.client.post('/v2/templates', template);
    return response.data;
  }

  async updateTemplate(id: string, template: any) {
    const response = await this.client.put(`/v2/templates/${id}`, template);
    return response.data;
  }

  async deleteTemplate(id: string) {
    const response = await this.client.delete(`/v2/templates/${id}`);
    return response.data;
  }

  // User endpoints
  async login(email: string, password: string) {
    const response = await this.client.post('/v2/auth/login', { email, password });
    const { accessToken } = response.data;
    localStorage.setItem('auth_token', accessToken);
    return response.data;
  }

  async register(email: string, username: string, password: string) {
    const response = await this.client.post('/v2/auth/register', { email, username, password });
    return response.data;
  }

  async logout() {
    localStorage.removeItem('auth_token');
    await this.client.post('/v2/auth/logout');
  }

  async getUser() {
    const response = await this.client.get('/v2/auth/me');
    return response.data;
  }

  // Dashboard endpoints
  async getDashboardStats() {
    const response = await this.client.get('/v2/dashboard/stats');
    return response.data;
  }

  async getHourlyTrend(hours: number = 24) {
    const response = await this.client.get('/v2/dashboard/trend', { 
      params: { hours } 
    });
    return response.data;
  }

  async getAlerts(limit: number = 10) {
    const response = await this.client.get('/v2/dashboard/alerts', {
      params: { limit }
    });
    return response.data;
  }
}

export const apiService = new ApiService();