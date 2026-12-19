<script setup>
// 根组件：顶栏 + 路由出口。
// 未登录时顶栏只留品牌名。登录后显示分类、商品、购物车、订单、用户、角色、权限、用户名和退出。
// 分类、商品、用户、角色菜单按列表权限显示：没有对应 list 权限就看不到入口。
// 购物车只要求登录，登录后就能打开。件数来自购物车 store，加购后顶栏会跟着变。
import { watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import { useAuthStore } from './stores/auth.js'
import { useCartStore } from './stores/cart.js'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const cart = useCartStore()
const { isLoggedIn, username, loggingOut } = storeToRefs(auth)
const { totalQuantity } = storeToRefs(cart)

// 顶栏菜单按列表权限显示。viewer 没有 user:list、role:list，所以看不到「用户」「角色」。
const canSeeCategories = () => auth.hasPermission('category:list')
const canSeeProducts = () => auth.hasPermission('product:list')
const canSeeUsers = () => auth.hasPermission('user:list')
const canSeeRoles = () => auth.hasPermission('role:list')

async function onLogout() {
  // 先让后端把当前 token 写入黑名单，再清本地会话。这样旧 token 不能继续调接口。
  await auth.logout()
  cart.reset()
  router.replace('/login')
}

// 登录后拉一次购物车，顶栏才能显示件数。退出后清掉，避免下一个账号看到旧件数。
watch(
  isLoggedIn,
  async (loggedIn) => {
    if (loggedIn) {
      await cart.loadList()
      return
    }
    cart.reset()
  },
  { immediate: true },
)
</script>

<template>
  <div class="min-h-screen bg-canvas font-sans text-ink">
    <!-- 苹果官网那种细顶栏：贴顶、半透明、背后内容能透出来。 -->
    <header class="sticky top-0 z-20 border-b border-black/8 bg-white/72 backdrop-blur-xl">
      <div class="mx-auto flex h-12 w-[min(1080px,calc(100%-48px))] items-center justify-between gap-4 max-[760px]:w-[min(1080px,calc(100%-32px))]">
        <router-link :to="isLoggedIn ? '/' : '/login'" class="text-[17px] font-semibold tracking-tight text-ink no-underline">miniShop</router-link>
        <nav v-if="isLoggedIn" class="flex min-w-0 items-center gap-4 overflow-x-auto text-[13px] max-[760px]:gap-3">
          <router-link
            v-if="canSeeCategories()"
            to="/"
            class="no-underline"
            :class="route.path === '/' ? 'text-ink' : 'text-mute'"
          >
            分类
          </router-link>
          <router-link
            v-if="canSeeProducts()"
            to="/products"
            class="no-underline"
            :class="route.path === '/products' ? 'text-ink' : 'text-mute'"
          >
            商品
          </router-link>
          <router-link
            to="/cart"
            class="no-underline"
            :class="route.path === '/cart' ? 'text-ink' : 'text-mute'"
          >
            购物车{{ totalQuantity > 0 ? ` ${totalQuantity}` : '' }}
          </router-link>
          <router-link
            to="/orders"
            class="no-underline"
            :class="route.path === '/orders' || route.path.startsWith('/orders/') ? 'text-ink' : 'text-mute'"
          >
            订单
          </router-link>
          <router-link
            v-if="canSeeUsers()"
            to="/users"
            class="no-underline"
            :class="route.path === '/users' ? 'text-ink' : 'text-mute'"
          >
            用户
          </router-link>
          <router-link
            v-if="canSeeRoles()"
            to="/roles"
            class="no-underline"
            :class="route.path === '/roles' ? 'text-ink' : 'text-mute'"
          >
            角色
          </router-link>
          <router-link
            to="/access"
            class="no-underline"
            :class="route.path === '/access' ? 'text-ink' : 'text-mute'"
          >
            权限
          </router-link>
          <span class="max-w-[8em] truncate text-mute">{{ username }}</span>
          <button
            class="h-8 w-auto shrink-0 cursor-pointer rounded-full border-0 bg-[#e8e8ed] px-3 text-[13px] text-ink disabled:cursor-not-allowed disabled:opacity-40"
            type="button"
            :disabled="loggingOut"
            @click="onLogout"
          >
            {{ loggingOut ? '退出中…' : '退出' }}
          </button>
        </nav>
      </div>
    </header>
    <router-view />
  </div>
</template>
