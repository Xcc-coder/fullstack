/**
 * 路由表。现在只有一个首页，后面如果加商品页，在 routes 里继续追加即可。
 */
import { createRouter, createWebHistory } from 'vue-router'
import CategoryDebugView from '../views/CategoryDebugView.vue'

const router = createRouter({
  // HTML5 history。开发时 Vite、以后如果把 dist 交给同一域名，都走这种路径。
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      name: 'category-debug',
      // 分类调试首页。
      component: CategoryDebugView,
    },
  ],
})

export default router
