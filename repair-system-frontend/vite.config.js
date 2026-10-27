import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  server: {
    port: 5173,
    proxy: {
      // 后端接口本身就以 /api 开头（@RequestMapping("/api/auth") 等），
      // 所以这里只做转发，不能剥掉 /api 前缀，否则后端全部 404。
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      // 上传后的图片由后端 /uploads/** 提供，这里同样转发
      '/uploads': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  }
})
