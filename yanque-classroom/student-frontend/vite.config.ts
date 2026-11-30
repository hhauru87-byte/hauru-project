import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  server: {
    // 支付宝同步回跳使用 127.0.0.1，因此开发服务器必须监听 IPv4，
    // 避免 Vite 仅监听 ::1 时浏览器访问 127.0.0.1 被拒绝。
    host: '127.0.0.1',
    port: 5174,
    strictPort: true,
    proxy: {
            '/yq-admin': {
                target: process.env.VITE_API_TARGET || 'http://localhost:8080',
                changeOrigin: true,
            },
    },
  },
});
