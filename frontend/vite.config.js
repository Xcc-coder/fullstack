// Vite 配置文件。用户自己执行 npm run dev 时才会启动开发服务器。
// 本仓库约定：助手不执行 npm run dev / vite，避免占用端口。
import vue from '@vitejs/plugin-vue'
import UnoCSS from 'unocss/vite'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [
    // UnoCSS 必须放在 vue 插件前面，这样模板里的原子类能被正确收集。
    UnoCSS(),
    // 编译 .vue 单文件组件。
    vue(),
  ],
  // 根路径用 /。页面入口就是 http://localhost:5173/ ，不要改成相对路径，否则刷新子路由会找不到资源。
  base: '/',
  server: {
    // host: true 等于监听 0.0.0.0，同时接受 localhost、127.0.0.1 和本机局域网地址。
    // 之前没写 host 时，Vite 默认只绑 localhost。在部分 Windows 环境下 localhost 走 IPv6，
    // 浏览器如果打开 http://127.0.0.1:5173，就会得到 ERR_CONNECTION_REFUSED。
    host: true,
    // 前端开发端口。这不是后端 8080。打开错端口、或根本没执行 npm run dev，浏览器都会拒绝连接。
    port: 5173,
    // 5173 被占用时直接失败，不要悄悄换到 5174，避免用户还去打开旧地址。
    strictPort: true,
    proxy: {
      // 页面和 axios 只请求相对路径 /api/...
      // 浏览器把请求发给当前 Vite 地址，再由这里转到 IDEA 里的后端。
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
})
