import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { resolve } from 'path'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': resolve(__dirname, 'src')
    }
  },
  server: {
    port: 38080,
    host: '127.0.0.1',
    strictPort: true,
    hmr: {
      host: '127.0.0.1',
      port: 38080
    },
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:38081',
        changeOrigin: true
      },
      '/ws': {
        target: 'ws://127.0.0.1:38081',
        ws: true
      }
    }
  }
})
