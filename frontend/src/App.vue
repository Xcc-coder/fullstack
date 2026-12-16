<script setup>
// 根组件：顶栏 + 路由出口。分类业务仍在 views 里，这里只负责整站外壳。
</script>

<template>
  <div class="min-h-screen bg-canvas font-sans text-ink">
    <!-- 苹果官网那种细顶栏：贴顶、半透明、背后内容能透出来。 -->
    <header class="sticky top-0 z-20 border-b border-black/8 bg-white/72 backdrop-blur-xl">
      <div class="mx-auto flex h-12 w-[min(1080px,calc(100%-48px))] items-center justify-between max-[760px]:w-[min(1080px,calc(100%-32px))]">
        <div class="text-[17px] font-semibold tracking-tight">miniShop</div>
        <div class="text-[12px] text-mute">分类</div>
      </div>
    </header>
    <router-view />
  </div>
</template>
