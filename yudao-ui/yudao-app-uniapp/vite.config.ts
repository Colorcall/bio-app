import { defineConfig } from 'vite';
import uni from '@dcloudio/vite-plugin-uni';
import { resolve } from 'path';
import { readFileSync } from 'node:fs';

// The App service has no DOM. Ship the pinned library as local view assets
// (including its licence) instead of evaluating it during app bootstrap.
function appMapFiles(): import('vite').Plugin {
  return {
    name: 'app-map-files',
    apply: 'build',
    generateBundle() {
      if (!['app', 'app-android', 'app-ios', 'app-plus'].includes(process.env.UNI_PLATFORM || '')) return;
      const root = resolve(__dirname, 'node_modules/leaflet');
      for (const file of ['leaflet.js', 'leaflet.css', 'images/layers.png', 'images/layers-2x.png',
        'images/marker-icon.png', 'images/marker-icon-2x.png', 'images/marker-shadow.png', 'LICENSE']) {
        this.emitFile({
          type: 'asset', fileName: 'static/leaflet/' + file,
          source: readFileSync(resolve(root, file === 'LICENSE' ? file : 'dist/' + file))
        });
      }
    }
  };
}

const manifest = JSON.parse(readFileSync(resolve(__dirname, 'src/manifest.json'), 'utf8'));
export default defineConfig({
  define: { __FIELD_VERSION__: JSON.stringify(manifest.versionName) },
  plugins: [uni(), appMapFiles()],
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
