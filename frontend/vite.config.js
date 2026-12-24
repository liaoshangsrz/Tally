import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) }
  },
  server: {
    // 5173 被本机以前的项目占过，这里固定用 5175，避免撞端口
    port: 5175,
    strictPort: false,
    // 同时监听 IPv4 和 IPv6，127.0.0.1 与 localhost 都能打开
    host: true,
    proxy: {
      // 开发期把 /api 转发到 Spring Boot
      '/api': { target: 'http://127.0.0.1:8080', changeOrigin: true }
    }
  }
})
