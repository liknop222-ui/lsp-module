import { defineConfig } from 'vite';
import vue from '@vitejs/plugin-vue';
import { resolve } from 'path';
export default defineConfig({
    plugins: [vue()],
    resolve: {
        alias: {
            '@': resolve(__dirname, 'frontend/src'),
            '@components': resolve(__dirname, 'frontend/src/components'),
            '@composables': resolve(__dirname, 'frontend/src/composables'),
            '@stores': resolve(__dirname, 'frontend/src/stores'),
            '@algorithms': resolve(__dirname, 'frontend/src/algorithms'),
            '@services': resolve(__dirname, 'frontend/src/services'),
            '@utils': resolve(__dirname, 'frontend/src/utils'),
            '@types': resolve(__dirname, 'frontend/src/types'),
            '@shared': resolve(__dirname, 'shared')
        }
    },
    root: resolve(__dirname, 'frontend'),
    build: {
        outDir: resolve(__dirname, 'dist'),
        sourcemap: true,
        rollupOptions: {
            output: {
                manualChunks: {
                    'vue-vendor': ['vue', 'vue-router', 'pinia'],
                    'chart-vendor': ['chart.js', 'vue-chartjs']
                }
            }
        }
    },
    server: {
        port: 3000,
        proxy: {
            '/api': {
                target: 'http://localhost:3001',
                changeOrigin: true
            }
        }
    },
    test: {
        environment: 'jsdom',
        globals: true
    }
});
