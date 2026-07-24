// ============================================================
// API Service - Backend communication layer
// ============================================================
import axios from 'axios';
class ApiService {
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
        this.client.interceptors.request.use((config) => {
            const token = localStorage.getItem('auth_token');
            if (token) {
                config.headers.Authorization = `Bearer ${token}`;
            }
            return config;
        }, (error) => Promise.reject(error));
        // Response interceptor
        this.client.interceptors.response.use((response) => response, (error) => {
            if (error.response?.status === 401) {
                localStorage.removeItem('auth_token');
                window.location.href = '/login';
            }
            return Promise.reject(error);
        });
    }
    // Obfuscation endpoints
    async obfuscate(request) {
        const response = await this.client.post('/v2/obfuscate', request);
        return response.data;
    }
    async batchObfuscate(request) {
        const response = await this.client.post('/v2/obfuscate/batch', request);
        return response.data;
    }
    // Detection endpoints
    async detectThreat(text) {
        const response = await this.client.post('/v2/detect', { text });
        return response.data;
    }
    async analyzeText(text) {
        const response = await this.client.post('/v2/analyze', { text });
        return response.data;
    }
    async translateText(text, direction = 'auto', preferredProvider) {
        const response = await this.client.post('/v2/translate', { text, direction, preferredProvider });
        return response.data;
    }
    // Template endpoints
    async getTemplates(category) {
        const params = category ? { category } : {};
        const response = await this.client.get('/v2/templates', { params });
        return response.data;
    }
    async getTemplate(id) {
        const response = await this.client.get(`/v2/templates/${id}`);
        return response.data;
    }
    async createTemplate(template) {
        const response = await this.client.post('/v2/templates', template);
        return response.data;
    }
    async updateTemplate(id, template) {
        const response = await this.client.put(`/v2/templates/${id}`, template);
        return response.data;
    }
    async deleteTemplate(id) {
        const response = await this.client.delete(`/v2/templates/${id}`);
        return response.data;
    }
    // User endpoints
    async login(email, password) {
        const response = await this.client.post('/v2/auth/login', { email, password });
        const { accessToken } = response.data;
        localStorage.setItem('auth_token', accessToken);
        return response.data;
    }
    async register(email, username, password) {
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
    async getHourlyTrend(hours = 24) {
        const response = await this.client.get('/v2/dashboard/trend', {
            params: { hours }
        });
        return response.data;
    }
    async getAlerts(limit = 10) {
        const response = await this.client.get('/v2/dashboard/alerts', {
            params: { limit }
        });
        return response.data;
    }
}
export const apiService = new ApiService();
