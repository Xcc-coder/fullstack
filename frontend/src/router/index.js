/**
 * 路由表。
 * /login 是登录页。
 * / 是分类页，/products 是商品页，/cart 是购物车页，/orders 是订单列表，/orders/:id 是订单详情。
 * /users 是用户管理，/roles 是角色管理，/access 是当前角色权限调试页。
 * 未登录会先被带到登录页。
 */
import { createRouter, createWebHistory } from 'vue-router'
import CategoryDebugView from '../views/CategoryDebugView.vue'
import ProductCreateView from '../views/ProductCreateView.vue'
import CartView from '../views/CartView.vue'
import OrderListView from '../views/OrderListView.vue'
import OrderView from '../views/OrderView.vue'
import AccessDebugView from '../views/AccessDebugView.vue'
import UserAdminView from '../views/UserAdminView.vue'
import RoleAdminView from '../views/RoleAdminView.vue'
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
    {
      path: '/cart',
      name: 'cart',
      // 当前登录用户的购物车。只要求登录，不另挂商品管理权限。
      component: CartView,
    },
    {
      path: '/orders',
      name: 'order-list',
      // 当前登录用户自己的订单列表。只要求登录。
      component: OrderListView,
    },
    {
      path: '/orders/:id',
      name: 'order-detail',
      // 当前登录用户自己的订单详情。只要求登录。
      component: OrderView,
    },
    {
      path: '/users',
      name: 'user-admin',
      // 用户管理。需要 user:list。
      component: UserAdminView,
    },
    {
      path: '/roles',
      name: 'role-admin',
      // 角色管理。需要 role:list。
      component: RoleAdminView,
    },
    {
      path: '/access',
      name: 'access-debug',
      // 当前角色和权限。登录后即可打开，方便对照 admin 和 viewer 的差别。
      component: AccessDebugView,
    },
  ],
})

// 进入页面前检查登录态。
// 没有 token 就去登录页。有 token 时，刷新后还没拉过 /me，就先请求一次，把角色和权限补齐。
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
  if (!auth.meLoaded) {
    try {
      await auth.loadMe()
    } catch {
      auth.clearSession()
      return '/login'
    }
  }
  // 打开分类页但没有列表权限时，转到还能看的页面，避免一进来就空白或 403。
  if (to.path === '/' && !auth.hasPermission('category:list')) {
    if (auth.hasPermission('product:list')) {
      return '/products'
    }
    return '/access'
  }
  if (to.path === '/products' && !auth.hasPermission('product:list')) {
    if (auth.hasPermission('category:list')) {
      return '/'
    }
    return '/access'
  }
  // 没有用户或角色列表权限时，转到权限页。
  // 前端藏菜单只是体验；就算有人手改地址栏，这里也会拦住，后端接口仍会再返回 403。
  if (to.path === '/users' && !auth.hasPermission('user:list')) {
    return '/access'
  }
  if (to.path === '/roles' && !auth.hasPermission('role:list')) {
    return '/access'
  }
  return true
})

export default router
