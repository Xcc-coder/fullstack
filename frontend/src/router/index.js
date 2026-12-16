/**
 * 路由表。
 * / 是分类页，/products 是商品页。顶栏用这两个地址切换。
 */
import { createRouter, createWebHistory } from 'vue-router'
import CategoryDebugView from '../views/CategoryDebugView.vue'
import ProductCreateView from '../views/ProductCreateView.vue'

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
    {
      path: '/products',
      name: 'product-create',
      // 商品页：分页列表、详情、新增、修改、删除都在这里。
      component: ProductCreateView,
    },
  ],
})

export default router
