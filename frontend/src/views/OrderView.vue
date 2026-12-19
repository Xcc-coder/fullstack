<script setup>
// 订单详情页。调用 GET /api/orders/get?id=。
// 只能看到当前登录账号自己的订单。别人的订单会 404。
// 待支付订单可以取消。取消调用 POST /api/orders/cancel，成功后库存回补。
// 这一步还没有支付按钮。
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { cancelOrder, getOrder } from '../api/orders.js'

const route = useRoute()

const order = ref(null)
const loading = ref(false)
const error = ref('')
const errorStatus = ref(null)
const saving = ref(false)
const actionError = ref('')
const actionErrorStatus = ref(null)
const lastSuccess = ref('')

const orderId = computed(() => route.params.id)

function formatMoney(value) {
  if (value == null || value === '') {
    return '—'
  }
  return `¥ ${value}`
}

function formatTime(value) {
  if (!value) {
    return '—'
  }
  // 后端 LocalDateTime 一般是 2026-12-19T14:30:00 这种形式。页面上换成更好读的空格分隔。
  return String(value).replace('T', ' ')
}

async function loadOrder() {
  const id = orderId.value
  order.value = null
  error.value = ''
  errorStatus.value = null
  actionError.value = ''
  actionErrorStatus.value = null
  lastSuccess.value = ''
  if (id == null || String(id).trim() === '') {
    error.value = '缺少订单 id'
    return
  }
  loading.value = true
  try {
    order.value = await getOrder(id)
  } catch (err) {
    errorStatus.value = err && err.status != null ? err.status : null
    error.value = err && err.message ? err.message : '订单加载失败'
  } finally {
    loading.value = false
  }
}

async function onCancel() {
  if (!order.value || saving.value || order.value.status !== 10) {
    return
  }
  const confirmed = window.confirm(`确定取消订单 ${order.value.orderNo} 吗？取消后库存会加回去。`)
  if (!confirmed) {
    return
  }
  saving.value = true
  actionError.value = ''
  actionErrorStatus.value = null
  lastSuccess.value = ''
  try {
    order.value = await cancelOrder(order.value.id)
    lastSuccess.value = '订单已取消，库存已回补'
  } catch (err) {
    actionErrorStatus.value = err && err.status != null ? err.status : null
    actionError.value = err && err.message ? err.message : '取消失败'
  } finally {
    saving.value = false
  }
}

onMounted(loadOrder)
watch(orderId, loadOrder)
</script>

<template>
  <main class="overflow-x-visible bg-canvas pb-24">
    <section class="mx-auto w-[min(1080px,calc(100%-48px))] pt-16 pb-10 text-center max-[760px]:w-[min(1080px,calc(100%-32px))] max-[760px]:pt-10">
      <p class="mb-3 text-[19px] text-mute max-[760px]:text-[15px]">miniShop</p>
      <h1 class="m-0 text-[48px] leading-[1.05] font-semibold tracking-[-0.03em] text-ink max-[760px]:text-[36px]">订单详情</h1>
      <p class="mx-auto mt-4 mb-0 max-w-[28em] text-[18px] leading-relaxed text-mute max-[760px]:text-[16px]">
        这里显示下单当时的商品名和价格。待支付订单可以取消。这一步还没有支付。
      </p>
    </section>

    <div class="mx-auto w-[min(860px,calc(100%-48px))] max-[760px]:w-[min(860px,calc(100%-32px))]">
      <div v-if="loading" class="rounded-[28px] bg-white px-8 py-20 text-center">
        <div class="mx-auto mb-4 h-8 w-8 animate-pulse rounded-full bg-[#e8e8ed]"></div>
        <p class="m-0 text-[17px] text-mute">正在载入订单…</p>
      </div>

      <div v-else-if="error" class="rounded-[28px] bg-white px-8 py-20 text-center">
        <p class="m-0 text-[21px] font-semibold text-ink">订单没能载入</p>
        <p class="mx-auto mt-2 mb-0 max-w-[26em] text-[15px] text-danger">
          <span v-if="errorStatus !== null">HTTP {{ errorStatus }}：</span>{{ error }}
        </p>
        <router-link
          to="/orders"
          class="mt-6 inline-flex h-11 items-center rounded-full bg-brand px-6 text-[15px] text-white no-underline"
        >
          回到订单列表
        </router-link>
      </div>

      <template v-else-if="order">
        <p v-if="lastSuccess" class="mb-6 text-center text-[15px] text-mute">{{ lastSuccess }}</p>
        <div v-if="actionError" class="mb-8 text-center">
          <p class="m-0 text-[15px] text-danger">
            操作没有完成
            <span v-if="actionErrorStatus !== null">（HTTP {{ actionErrorStatus }}）</span>
            ：{{ actionError }}
          </p>
        </div>

        <section class="mb-6 rounded-[28px] bg-white px-7 py-7 max-[760px]:px-5">
          <p class="m-0 text-[14px] text-mute">订单号</p>
          <p class="mt-2 mb-0 text-[22px] font-semibold tracking-tight text-ink">{{ order.orderNo }}</p>
          <p class="mt-4 mb-0 text-[15px] text-ink">
            {{ order.statusText || '待支付' }}
            <span class="text-mute"> · {{ formatTime(order.createdAt) }}</span>
          </p>
          <p class="mt-4 mb-0 text-[28px] font-semibold tracking-tight text-ink">{{ formatMoney(order.totalAmount) }}</p>
          <p class="mt-2 mb-0 text-[14px] text-mute">共 {{ order.totalQuantity }} 件</p>
        </section>

        <ul class="m-0 flex list-none flex-col gap-4 p-0">
          <li
            v-for="item in order.items || []"
            :key="`${item.productId}-${item.productName}`"
            class="rounded-[22px] border border-[#ececf0] bg-white px-6 py-6"
          >
            <div class="flex items-start justify-between gap-4 max-[760px]:flex-col">
              <div>
                <div class="text-[22px] font-semibold tracking-tight text-ink">{{ item.productName }}</div>
                <div class="mt-2 text-[14px] text-mute">
                  {{ formatMoney(item.productPrice) }} · 数量 {{ item.quantity }}
                </div>
              </div>
              <div class="text-[18px] font-semibold text-ink">{{ formatMoney(item.amount) }}</div>
            </div>
          </li>
        </ul>

        <div class="mt-8 flex flex-wrap justify-center gap-3">
          <button
            v-if="order.status === 10"
            class="h-11 min-w-[120px] cursor-pointer rounded-full border border-[#f0c7c7] bg-[#fff5f5] px-6 text-[15px] text-danger disabled:cursor-not-allowed disabled:opacity-40"
            type="button"
            :disabled="saving"
            @click="onCancel"
          >
            {{ saving ? '正在取消…' : '取消订单' }}
          </button>
          <router-link
            to="/orders"
            class="inline-flex h-11 items-center rounded-full bg-brand px-6 text-[15px] text-white no-underline"
          >
            我的订单
          </router-link>
          <router-link
            to="/products"
            class="inline-flex h-11 items-center rounded-full bg-[#e8e8ed] px-6 text-[15px] text-ink no-underline"
          >
            继续选商品
          </router-link>
        </div>
      </template>
    </div>
  </main>
</template>
