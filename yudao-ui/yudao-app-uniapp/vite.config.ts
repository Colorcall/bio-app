import { defineConfig } from 'vite';
import uni from '@dcloudio/vite-plugin-uni';
import { resolve } from 'path';
import { readFileSync } from 'node:fs';
import { execFileSync } from 'node:child_process';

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

// An exported source archive has no .git directory. Only accept a commit hash,
// never an arbitrary CI string, and never embed a local path in a public build.
function sourceRevision(): string {
  const supplied = process.env.BIO_APP_COMMIT?.trim();
  const valid = /^(?:[a-f0-9]{40}|[a-f0-9]{64})$/i;
  if (supplied && !valid.test(supplied)) throw new Error('BIO_APP_COMMIT must be a full Git commit hash');
  const git = (...args: string[]) => execFileSync('git', args, {
    cwd: __dirname, encoding: 'utf8', stdio: ['ignore', 'pipe', 'ignore'], windowsHide: true, timeout: 4000
  }).trim();
  let revision: string;
  try {
    git('ls-files', '--error-unmatch', 'src/manifest.json');
    revision = git('rev-parse', '--verify', 'HEAD');
  } catch {
    return supplied ? supplied.toLowerCase().slice(0, 7) : '';
  }
  if (!valid.test(revision)) return '';
  if (supplied && supplied.toLowerCase() !== revision) throw new Error('BIO_APP_COMMIT does not match the checkout');
  try {
    const modified = git('status', '--porcelain', '--untracked-files=normal', '--',
      'src', 'vite.config.ts', 'package.json', 'pnpm-lock.yaml', 'tsconfig.json');
    return revision.slice(0, 7) + (modified ? ' + 本地修改' : '');
  } catch {
    return '';
  }
}

const target = process.env.UNI_PLATFORM === 'app'
  ? process.env.UNI_UTS_PLATFORM || 'app'
  : process.env.UNI_PLATFORM || 'h5';
const platforms: Record<string, string> = {
  'app-android': 'Android', 'app-ios': 'iOS', 'app-harmony': 'HarmonyOS',
  'app': 'App', 'app-plus': 'App', 'h5': 'H5', 'mp-weixin': '微信小程序'
};
export default defineConfig({
  define: {
    __FIELD_BUILD__: JSON.stringify({
      version: manifest.versionName, code: String(manifest.versionCode),
      platform: platforms[target] || 'App', revision: sourceRevision()
    })
  },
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
      '/ai-api': {
        target: 'http://127.0.0.1:8000',
        changeOrigin: true,
      },
      '/admin-api': {
        target: 'http://127.0.0.1:48081', // 本项目独立后端，避免连接其他项目的 48080 服务
        changeOrigin: true,
      }
    }
  }
});
