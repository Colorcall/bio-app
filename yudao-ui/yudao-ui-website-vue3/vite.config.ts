import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import path from 'path'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': path.resolve(__dirname, 'src')
    }
  },
  server: {
    host: '0.0.0.0',
    port: 5174,
    strictPort: true,
    proxy: {
      '/app-api': {
        target: 'http://localhost:48080',
        changeOrigin: true,
        secure: false,
        headers: {
          // dev default tenant; override via localStorage WEBSITE_TENANT_ID used in axios
          'tenant-id': '1'
        }
      }
    }
  },
  preview: {
    port: 5174
  }
})
