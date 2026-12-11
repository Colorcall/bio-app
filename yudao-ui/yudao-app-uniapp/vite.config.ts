import { defineConfig } from 'vite';
import uni from '@dcloudio/vite-plugin-uni';
import { resolve } from 'path';

export default defineConfig({
  plugins: [uni()],
  resolve: {
    alias: {
      '@': resolve(__dirname, 'src'),
      // 使用库自带的浏览器 ESM 包，兼容 uni-app 对 pnpm 链接的解析。
      'shpjs': resolve(__dirname, 'node_modules/shpjs/dist/shp.esm.js'),
      'proj4': resolve(__dirname, 'node_modules/proj4/dist/proj4.js'),
    },
  },
  server: {
    // Local Wi-Fi preview for phones; this development server must not be exposed to the internet.
    host: '0.0.0.0',
    port: 5176,
    strictPort: true,
    proxy: {
      '/admin-api': {
        target: 'http://127.0.0.1:48081', // 本项目独立后端，避免连接其他项目的 48080 服务
        changeOrigin: true,
      }
    }
  }
});
