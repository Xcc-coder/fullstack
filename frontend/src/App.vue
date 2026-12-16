<script setup>
// 根组件：顶栏 + 路由出口。分类页和商品新增页都从这里切换。
import { useRoute } from 'vue-router'

const route = useRoute()
</script>

<template>
  <div class="min-h-screen bg-canvas font-sans text-ink">
    <!-- 苹果官网那种细顶栏：贴顶、半透明、背后内容能透出来。 -->
    <header class="sticky top-0 z-20 border-b border-black/8 bg-white/72 backdrop-blur-xl">
      <div class="mx-auto flex h-12 w-[min(1080px,calc(100%-48px))] items-center justify-between gap-4 max-[760px]:w-[min(1080px,calc(100%-32px))]">
        <router-link to="/" class="text-[17px] font-semibold tracking-tight text-ink no-underline">miniShop</router-link>
        <nav class="flex items-center gap-5 text-[13px]">
          <router-link
            to="/"
            class="no-underline"
            :class="route.path === '/' ? 'text-ink' : 'text-mute'"
          >
            分类
          </router-link>
          <router-link
            to="/products"
            class="no-underline"
            :class="route.path === '/products' ? 'text-ink' : 'text-mute'"
          >
            商品
          </router-link>
        </nav>
      </div>
    </header>
    <router-view />
  </div>
</template>
