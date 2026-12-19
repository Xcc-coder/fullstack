// 前端入口。Vite 加载 index.html 后执行这里。
import { createApp } from 'vue'
import { createPinia } from 'pinia'
// UnoCSS 生成的原子类。没有这一行，模板里的 class 不会生效。
import 'virtual:uno.css'
import './style.css'
import App from './App.vue'
import router from './router/index.js'

const app = createApp(App)

// Pinia 必须在组件使用 store 之前装上。
app.use(createPinia())
// 路由负责登录页、分类页、商品页、购物车页、订单列表、订单详情和权限调试页。未登录访问业务页会转到 /login。
app.use(router)
app.mount('#app')
