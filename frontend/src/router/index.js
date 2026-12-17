/**
 * 路由表。
 * /login 是登录页。
 * / 是分类页，/products 是商品页。未登录会先被带到登录页。
 */
import { createRouter, createWebHistory } from 'vue-router'
import CategoryDebugView from '../views/CategoryDebugView.vue'
import ProductCreateView from '../views/ProductCreateView.vue'
import LoginView from '../views/LoginView.vue'
import { useAuthStore } from '../stores/auth.js'

const router = createRouter({
  // HTML5 history。开发时 Vite、以后如果把 dist 交给同一域名，都走这种路径。
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'login',
      // 登录页。不需要先有 token。
      component: LoginView,
      meta: { public: true },
    },
    {
      path: '/',
      name: 'category-debug',
      // 分类调试首页。需要登录。
      component: CategoryDebugView,
    },
    {
      path: '/products',
      name: 'product-create',
      // 商品页：分页列表、详情、新增、修改、删除都在这里。需要登录。
      component: ProductCreateView,
    },
  ],
})

// 进入页面前检查登录态。
// 没有 token 就去登录页。有 token 但还没用户名时，先请求 /api/auth/me。
router.beforeEach(async (to) => {
  const auth = useAuthStore()
  if (to.meta.public) {
    if (auth.isLoggedIn && to.path === '/login') {
      return '/'
    }
    return true
  }
  if (!auth.isLoggedIn) {
    return '/login'
  }
  if (!auth.username) {
    try {
      await auth.loadMe()
    } catch {
      auth.clearSession()
      return '/login'
    }
  }
  return true
})

export default router
