import { defineConfig } from 'vite';
import uni from '@dcloudio/vite-plugin-uni';
import { resolve } from 'path';

export default defineConfig({
  plugins: [uni()],
  resolve: {
    alias: {
      '@': resolve(__dirname, 'src'),
    },
  },
  server: {
    port: 5176,
    proxy: {
      '/admin-api': {
        target: 'http://127.0.0.1:48080', // 指向后台系统后端服务
        changeOrigin: true,
      },
      '/ai-api': {
        target: 'http://127.0.0.1:5000', // 指向 Python FastAPI AI 智能微服务
        changeOrigin: true,
      }
    }
  }
});
