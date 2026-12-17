<script setup>
// 根组件：顶栏 + 路由出口。
// 未登录时顶栏只留品牌名。登录后显示分类、商品、权限、用户名和退出。
// 分类、商品菜单按列表权限显示：没有 category:list 就看不到「分类」。
import { useRoute, useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import { useAuthStore } from './stores/auth.js'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const { isLoggedIn, username } = storeToRefs(auth)

const canSeeCategories = () => auth.hasPermission('category:list')
const canSeeProducts = () => auth.hasPermission('product:list')

function onLogout() {
  auth.clearSession()
  router.replace('/login')
}
</script>

<template>
  <div class="min-h-screen bg-canvas font-sans text-ink">
    <!-- 苹果官网那种细顶栏：贴顶、半透明、背后内容能透出来。 -->
    <header class="sticky top-0 z-20 border-b border-black/8 bg-white/72 backdrop-blur-xl">
      <div class="mx-auto flex h-12 w-[min(1080px,calc(100%-48px))] items-center justify-between gap-4 max-[760px]:w-[min(1080px,calc(100%-32px))]">
        <router-link :to="isLoggedIn ? '/' : '/login'" class="text-[17px] font-semibold tracking-tight text-ink no-underline">miniShop</router-link>
        <nav v-if="isLoggedIn" class="flex items-center gap-4 text-[13px] max-[760px]:gap-3">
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
            to="/access"
            class="no-underline"
            :class="route.path === '/access' ? 'text-ink' : 'text-mute'"
          >
            权限
          </router-link>
          <span class="max-w-[8em] truncate text-mute">{{ username }}</span>
          <button
            class="h-8 w-auto shrink-0 cursor-pointer rounded-full border-0 bg-[#e8e8ed] px-3 text-[13px] text-ink"
            type="button"
            @click="onLogout"
          >
            退出
          </button>
        </nav>
      </div>
    </header>
    <router-view />
  </div>
</template>
