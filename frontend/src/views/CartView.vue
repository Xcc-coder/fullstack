<script setup>
// 购物车页。数据来自当前登录用户的 Redis Hash。
// 调用 GET /api/cart/list、POST /api/cart/update、POST /api/cart/delete。
// 数量加减会提交修改后的数量。减到 1 再减，会询问是否删除。
// 「提交订单」调用 POST /api/orders/create。成功后跳到订单详情。这一步还没有支付。
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import { useCartStore } from '../stores/cart.js'

const router = useRouter()
const cart = useCartStore()
const {
  items,
  totalQuantity,
  totalAmount,
  listLoading,
  listError,
  saving,
  lastError,
  lastErrorStatus,
  lastSuccess,
  isEmpty,
  hasUnavailable,
} = storeToRefs(cart)

const canCheckout = () => !saving.value && !listLoading.value && !isEmpty.value && !hasUnavailable.value

function formatMoney(value) {
  if (value == null || value === '') {
    return '—'
  }
  return `¥ ${value}`
}

function unavailableText(item) {
  if (!item || item.available !== false) {
    return ''
  }
  if (item.price == null) {
    return '商品已下架或已删除，请从购物车删除。'
  }
  if (item.status !== 1) {
    return '商品已下架，请从购物车删除。'
  }
  return '库存不足，请减少数量或删除。'
}

async function onMinus(item) {
  if (!item || saving.value) {
    return
  }
  if (item.quantity <= 1) {
    await onDelete(item)
    return
  }
  try {
    await cart.updateQuantity(item.productId, item.quantity - 1)
  } catch {
    // 错误已经写进 store。
  }
}

async function onPlus(item) {
  if (!item || saving.value) {
    return
  }
  try {
    await cart.updateQuantity(item.productId, item.quantity + 1)
  } catch {
    // 错误已经写进 store。
  }
}

async function onDelete(item) {
  const name = item && item.name ? item.name : `商品 ${item.productId}`
  const confirmed = window.confirm(`确定从购物车删除「${name}」吗？`)
  if (!confirmed) {
    return
  }
  try {
    await cart.remove(item.productId)
  } catch {
    // 错误已经写进 store。
  }
}

async function onCheckout() {
  if (!canCheckout()) {
    return
  }
  const confirmed = window.confirm(`确定提交订单吗？合计 ${formatMoney(totalAmount.value)}，共 ${totalQuantity.value} 件。`)
  if (!confirmed) {
    return
  }
  try {
    const order = await cart.checkout()
    // 订单已生成但购物车没清掉时，留在本页看提示，避免用户以为购物车已经空了。
    if (order && order.cartCleared === false) {
      return
    }
    if (order && order.id != null) {
      await router.push(`/orders/${order.id}`)
    }
  } catch {
    // 错误已经写进 store。下单失败时购物车应保持原样。
  }
}

onMounted(async () => {
  await cart.loadList()
})
</script>

<template>
  <main class="overflow-x-visible bg-canvas pb-24">
    <section class="mx-auto w-[min(1080px,calc(100%-48px))] pt-16 pb-10 text-center max-[760px]:w-[min(1080px,calc(100%-32px))] max-[760px]:pt-10">
      <p class="mb-3 text-[19px] text-mute max-[760px]:text-[15px]">miniShop</p>
      <h1 class="m-0 text-[48px] leading-[1.05] font-semibold tracking-[-0.03em] text-ink max-[760px]:text-[36px]">购物车</h1>
      <p class="mx-auto mt-4 mb-0 max-w-[28em] text-[18px] leading-relaxed text-mute max-[760px]:text-[16px]">
        这里是当前登录账号自己的购物车。确认商品和数量后可以提交订单。如果提示库存不足，请刷新后减少数量再试。换一个账号登录，看到的是另一份数据。
      </p>
    </section>

    <div class="mx-auto w-[min(860px,calc(100%-48px))] max-[760px]:w-[min(860px,calc(100%-32px))]">
      <p v-if="lastSuccess" class="mb-6 text-center text-[15px] text-mute">{{ lastSuccess }}</p>

      <div v-if="lastError" class="mb-8 text-center">
        <p class="m-0 text-[15px] text-danger">
          操作没有完成
          <span v-if="lastErrorStatus !== null">（HTTP {{ lastErrorStatus }}）</span>
          ：{{ lastError }}
        </p>
      </div>

      <div class="mb-5 flex items-end justify-between gap-4 max-[760px]:flex-col max-[760px]:items-stretch">
        <h2 class="m-0 text-[28px] font-semibold tracking-tight max-[760px]:text-[24px]">已选商品</h2>
        <button
          class="h-10 shrink-0 cursor-pointer rounded-full border-0 bg-[#e8e8ed] px-5 text-[14px] text-ink disabled:cursor-not-allowed disabled:opacity-40"
          type="button"
          :disabled="listLoading"
          @click="cart.loadList()"
        >
          刷新
        </button>
      </div>

      <div v-if="listLoading" class="rounded-[28px] bg-white px-8 py-20 text-center">
        <div class="mx-auto mb-4 h-8 w-8 animate-pulse rounded-full bg-[#e8e8ed]"></div>
        <p class="m-0 text-[17px] text-mute">正在载入购物车…</p>
      </div>

      <div v-else-if="listError" class="rounded-[28px] bg-white px-8 py-20 text-center">
        <p class="m-0 text-[21px] font-semibold text-ink">购物车没能载入</p>
        <p class="mx-auto mt-2 mb-0 max-w-[26em] text-[15px] text-danger">{{ listError }}</p>
      </div>

      <div v-else-if="isEmpty" class="rounded-[28px] bg-white px-8 py-20 text-center">
        <p class="m-0 text-[21px] font-semibold text-ink">购物车是空的</p>
        <p class="mx-auto mt-2 mb-0 max-w-[24em] text-[15px] text-mute">到「商品」页把上架商品加入购物车后，会出现在这里。</p>
        <router-link
          to="/products"
          class="mt-6 inline-flex h-11 items-center rounded-full bg-brand px-6 text-[15px] text-white no-underline"
        >
          去选商品
        </router-link>
      </div>

      <template v-else>
        <p v-if="hasUnavailable" class="mt-0 mb-4 text-[14px] text-danger">
          有商品当前不能购买。请删掉，或把数量改到库存以内。
        </p>

        <ul class="m-0 flex list-none flex-col gap-4 p-0">
          <li
            v-for="item in items"
            :key="item.productId"
            class="min-w-0 overflow-visible rounded-[22px] border bg-white px-6 py-6"
            :class="item.available === false ? 'border-[#f0c7c7]' : 'border-[#ececf0]'"
          >
            <div class="flex items-start justify-between gap-4 max-[760px]:flex-col">
              <div class="min-w-0">
                <div class="text-[22px] font-semibold tracking-tight text-ink">{{ item.name }}</div>
                <div class="mt-2 text-[14px] text-mute">
                  {{ formatMoney(item.price) }}
                  <span v-if="item.stock != null"> · 库存 {{ item.stock }}</span>
                  <span v-if="item.status != null"> · {{ item.status === 1 ? '上架' : '下架' }}</span>
                </div>
                <p v-if="item.available === false" class="mt-2 mb-0 text-[14px] text-danger">
                  {{ unavailableText(item) }}
                </p>
              </div>

              <div class="flex shrink-0 flex-col items-end gap-3 max-[760px]:w-full max-[760px]:items-stretch">
                <div class="text-[18px] font-semibold text-ink">{{ formatMoney(item.amount) }}</div>
                <div class="flex items-center gap-2">
                  <button
                    class="h-10 w-10 cursor-pointer rounded-full border-0 bg-[#e8e8ed] text-[18px] text-ink disabled:cursor-not-allowed disabled:opacity-40"
                    type="button"
                    :disabled="saving"
                    @click="onMinus(item)"
                  >
                    −
                  </button>
                  <span class="min-w-[36px] text-center text-[16px] text-ink">{{ item.quantity }}</span>
                  <button
                    class="h-10 w-10 cursor-pointer rounded-full border-0 bg-[#e8e8ed] text-[18px] text-ink disabled:cursor-not-allowed disabled:opacity-40"
                    type="button"
                    :disabled="saving || item.available === false"
                    @click="onPlus(item)"
                  >
                    +
                  </button>
                  <button
                    class="h-10 min-w-[72px] cursor-pointer rounded-full border border-[#f0c7c7] bg-[#fff5f5] px-4 text-[14px] text-danger disabled:cursor-not-allowed disabled:opacity-40"
                    type="button"
                    :disabled="saving"
                    @click="onDelete(item)"
                  >
                    删除
                  </button>
                </div>
              </div>
            </div>
          </li>
        </ul>

        <section class="mt-6 rounded-[28px] bg-white px-7 py-7 max-[760px]:px-5">
          <div class="flex items-end justify-between gap-4 max-[760px]:flex-col max-[760px]:items-stretch">
            <div>
              <p class="m-0 text-[14px] text-mute">共 {{ totalQuantity }} 件</p>
              <p class="mt-2 mb-0 text-[28px] font-semibold tracking-tight text-ink">{{ formatMoney(totalAmount) }}</p>
              <p class="mt-2 mb-0 text-[13px] text-mute">合计只统计当前可购买的商品。提交后会按当前库存扣减；库存不够时订单不会生成。</p>
            </div>
            <button
              class="h-11 min-w-[140px] cursor-pointer rounded-full border-0 bg-brand px-6 text-[15px] text-white disabled:cursor-not-allowed disabled:opacity-40"
              type="button"
              :disabled="!canCheckout()"
              @click="onCheckout"
            >
              {{ saving ? '正在提交…' : '提交订单' }}
            </button>
          </div>
        </section>
      </template>
    </div>
  </main>
</template>
