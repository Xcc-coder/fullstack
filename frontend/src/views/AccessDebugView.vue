<script setup>
// 当前角色和权限调试页。数据来自登录后的 /api/auth/me。
// 用 admin 和 viewer 分别登录，对照这里列出的权限，就能看出按钮为什么有的显示、有的隐藏。
// 管理员可以在「用户」「角色」页改分配关系。改完后刷新本页，这里列出的权限应跟着变。
import { computed } from 'vue'
import { storeToRefs } from 'pinia'
import { useAuthStore } from '../stores/auth.js'

const auth = useAuthStore()
const { username, roles, permissions } = storeToRefs(auth)

// 没有角色时给一句说明，避免空白卡片看起来像加载失败。
const hasRoles = computed(() => roles.value.length > 0)
const hasPermissions = computed(() => permissions.value.length > 0)

/** 角色在顶栏旁边也要用到，这里拼成「管理员（ADMIN）」这种可读文本。 */
function roleText(item) {
  if (!item) {
    return ''
  }
  if (item.name && item.code) {
    return `${item.name}（${item.code}）`
  }
  return item.name || item.code || ''
}
</script>

<template>
  <main class="overflow-x-visible bg-canvas pb-24">
    <section class="mx-auto w-[min(1080px,calc(100%-48px))] pt-16 pb-12 text-center max-[760px]:w-[min(1080px,calc(100%-32px))] max-[760px]:pt-10 max-[760px]:pb-8">
      <p class="mb-3 text-[19px] text-mute max-[760px]:text-[15px]">miniShop</p>
      <h1 class="m-0 text-[56px] leading-[1.05] font-semibold tracking-[-0.03em] text-ink max-[760px]:text-[40px]">当前权限</h1>
      <p class="mx-auto mt-4 mb-0 max-w-[30em] text-[19px] leading-relaxed text-mute max-[760px]:text-[16px]">
        这里列出登录后拿到的角色和权限。分类、商品、用户、角色页的按钮会按这些权限显示或隐藏。
      </p>
    </section>

    <div class="mx-auto grid w-[min(1080px,calc(100%-48px))] grid-cols-2 items-start gap-8 max-[900px]:grid-cols-1 max-[760px]:w-[min(1080px,calc(100%-32px))]">
      <section class="min-w-0 overflow-visible rounded-[28px] bg-white px-7 py-8 max-[760px]:px-5">
        <h2 class="m-0 text-[24px] font-semibold tracking-tight">账号</h2>
        <p class="mt-2 mb-6 text-[15px] leading-relaxed text-mute">当前登录名来自 /api/auth/me。</p>
        <p class="mt-0 mb-1 text-[13px] text-mute">用户名</p>
        <p class="mt-0 mb-6 text-[28px] leading-tight font-semibold tracking-tight">{{ username || '—' }}</p>
        <p class="mt-0 mb-2 text-[13px] text-mute">角色</p>
        <p v-if="!hasRoles" class="m-0 text-[15px] text-mute">这个账号还没有角色。执行 sql/seed-rbac.sql 后重新登录。</p>
        <ul v-else class="m-0 flex list-none flex-col gap-3 p-0">
          <li
            v-for="item in roles"
            :key="item.code"
            class="rounded-[18px] bg-canvas px-5 py-4 text-[16px] text-ink"
          >
            {{ roleText(item) }}
          </li>
        </ul>
      </section>

      <section class="min-w-0 overflow-visible rounded-[28px] bg-white px-7 py-8 max-[760px]:px-5">
        <h2 class="m-0 text-[24px] font-semibold tracking-tight">权限</h2>
        <p class="mt-2 mb-6 text-[15px] leading-relaxed text-mute">编码给程序判断，中文名给人看。没有某条权限时，对应按钮会隐藏；如果仍去调接口，后端返回 403。</p>
        <p v-if="!hasPermissions" class="m-0 text-[15px] text-mute">当前没有任何权限。分类和商品页会看不到列表，写操作也会被拒绝。</p>
        <ul v-else class="m-0 flex list-none flex-col gap-3 p-0">
          <li
            v-for="item in permissions"
            :key="item.code"
            class="rounded-[18px] bg-canvas px-5 py-4"
          >
            <div class="text-[16px] font-semibold text-ink">{{ item.name || item.code }}</div>
            <div class="mt-1 text-[13px] text-mute">{{ item.code }}</div>
          </li>
        </ul>
      </section>
    </div>
  </main>
</template>
