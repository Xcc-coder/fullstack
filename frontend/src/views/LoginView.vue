<script setup>
// 登录页。提交 POST /api/auth/login。
// 成功后保存 token，再进入分类页。
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import { useAuthStore } from '../stores/auth.js'

const router = useRouter()
const auth = useAuthStore()
const { loggingIn, lastError } = storeToRefs(auth)

const username = ref('')
const password = ref('')

async function onSubmit() {
  try {
    await auth.login(username.value, password.value)
    await router.replace('/')
  } catch {
    // 错误已经写进 auth.lastError，页面直接显示。
  }
}
</script>

<template>
  <!-- overflow-x-visible：不要靠裁切把超宽输入框藏起来。 -->
  <main class="overflow-x-visible bg-canvas pb-24">
    <section class="mx-auto w-[min(480px,calc(100%-48px))] pt-20 pb-10 text-center max-[760px]:w-[min(480px,calc(100%-32px))] max-[760px]:pt-12">
      <p class="mb-3 text-[19px] text-mute max-[760px]:text-[15px]">miniShop</p>
      <h1 class="m-0 text-[48px] leading-[1.05] font-semibold tracking-[-0.03em] text-ink max-[760px]:text-[36px]">登录</h1>
      <p class="mx-auto mt-4 mb-0 max-w-[22em] text-[18px] leading-relaxed text-mute max-[760px]:text-[16px]">
        登录后可以查看分类、商品、购物车和自己的订单。管理员还可以维护用户和角色。有写权限的账号才能新增、修改、删除。
      </p>
      <p class="mx-auto mt-3 mb-0 max-w-[26em] text-[14px] leading-relaxed text-mute">
        管理员 admin / admin123。只读访客 viewer / viewer123。
      </p>
    </section>

    <section class="mx-auto min-w-0 w-[min(480px,calc(100%-48px))] overflow-visible rounded-[28px] bg-white px-7 py-8 max-[760px]:w-[min(480px,calc(100%-32px))] max-[760px]:px-5">
      <p v-if="lastError" class="mt-0 mb-6 text-center text-[15px] text-danger">{{ lastError }}</p>

      <form class="min-w-0" @submit.prevent="onSubmit">
        <label class="mb-2 block text-[13px] text-mute" for="login-username">用户名</label>
        <input
          id="login-username"
          v-model="username"
          class="mb-5 block h-12 w-full rounded-2xl border border-line bg-[#fbfbfd] px-4 text-[17px] text-ink outline-none focus:border-brand"
          maxlength="50"
          autocomplete="username"
          placeholder="请输入用户名"
        />

        <label class="mb-2 block text-[13px] text-mute" for="login-password">密码</label>
        <input
          id="login-password"
          v-model="password"
          class="mb-6 block h-12 w-full rounded-2xl border border-line bg-[#fbfbfd] px-4 text-[17px] text-ink outline-none focus:border-brand"
          type="password"
          maxlength="50"
          autocomplete="current-password"
          placeholder="请输入密码"
        />

        <button
          class="h-11 w-full cursor-pointer rounded-full border-0 bg-brand px-5 text-[15px] text-white disabled:cursor-not-allowed disabled:opacity-40"
          type="submit"
          :disabled="loggingIn"
        >
          {{ loggingIn ? '正在登录…' : '登录' }}
        </button>
      </form>
    </section>
  </main>
</template>
