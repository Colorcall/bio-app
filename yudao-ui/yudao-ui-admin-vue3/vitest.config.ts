import { defineConfig } from 'vitest/config'
import vue from '@vitejs/plugin-vue'
import { resolve } from 'path'

export default defineConfig({
  plugins: [vue()],
  test: {
    environment: 'jsdom',
    css: {
      modules: {
        classNameStrategy: 'non-scoped'
      }
    },
    // Disable CSS processing to avoid errors with unknown extensions if handled by node
    // But vitest should handle it if using vite config.
    // Let's try to just use the alias and vue plugin.
  },
  resolve: {
    alias: {
      '@': resolve(__dirname, 'src')
    }
  }
})
