<script setup>
// 我的订单列表。调用 GET /api/orders/list。
// 只显示当前登录账号自己的订单。可按待支付 / 已取消筛选，并翻页。
// 点某一单进入详情。待支付订单可以在这里直接取消。
import { computed, onMounted, ref } from 'vue'
import { cancelOrder, listOrders } from '../api/orders.js'

const records = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const status = ref('')
const listLoading = ref(false)
const listError = ref('')
const saving = ref(false)
const lastError = ref('')
const lastErrorStatus = ref(null)
const lastSuccess = ref('')

const pageCount = computed(() => {
  if (!size.value) {
    return 1
  }
  return Math.max(1, Math.ceil(Number(total.value) / Number(size.value)))
})
const hasPrev = computed(() => page.value > 1)
const hasNext = computed(() => page.value < pageCount.value)
const isEmpty = computed(() => !listLoading.value && !listError.value && records.value.length === 0)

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
  return String(value).replace('T', ' ')
}

async function loadList() {
  listLoading.value = true
  listError.value = ''
  try {
    const params = { page: page.value, size: size.value }
    if (status.value !== '') {
      params.status = Number(status.value)
    }
    const data = await listOrders(params)
    records.value = data && Array.isArray(data.records) ? data.records : []
    total.value = data && data.total != null ? Number(data.total) : 0
    page.value = data && data.page != null ? Number(data.page) : page.value
    size.value = data && data.size != null ? Number(data.size) : size.value
  } catch (error) {
    records.value = []
    total.value = 0
    listError.value = error && error.message ? error.message : '订单列表加载失败'
  } finally {
    listLoading.value = false
  }
}

async function onFilterChange() {
  page.value = 1
  lastSuccess.value = ''
  lastError.value = ''
  await loadList()
}

async function prevPage() {
  if (!hasPrev.value || listLoading.value) {
    return
  }
  page.value -= 1
  await loadList()
}

async function nextPage() {
  if (!hasNext.value || listLoading.value) {
    return
  }
  page.value += 1
  await loadList()
}

async function onCancel(order) {
  if (!order || saving.value) {
    return
  }
  const confirmed = window.confirm(`确定取消订单 ${order.orderNo} 吗？取消后库存会加回去。`)
  if (!confirmed) {
    return
  }
  saving.value = true
  lastError.value = ''
  lastErrorStatus.value = null
  lastSuccess.value = ''
  try {
    await cancelOrder(order.id)
    lastSuccess.value = '订单已取消，库存已回补'
    await loadList()
  } catch (error) {
    lastErrorStatus.value = error && error.status != null ? error.status : null
    lastError.value = error && error.message ? error.message : '取消失败'
  } finally {
    saving.value = false
  }
}

onMounted(loadList)
</script>

<template>
  <main class="overflow-x-visible bg-canvas pb-24">
    <section class="mx-auto w-[min(1080px,calc(100%-48px))] pt-16 pb-10 text-center max-[760px]:w-[min(1080px,calc(100%-32px))] max-[760px]:pt-10">
      <p class="mb-3 text-[19px] text-mute max-[760px]:text-[15px]">miniShop</p>
      <h1 class="m-0 text-[48px] leading-[1.05] font-semibold tracking-[-0.03em] text-ink max-[760px]:text-[36px]">我的订单</h1>
      <p class="mx-auto mt-4 mb-0 max-w-[28em] text-[18px] leading-relaxed text-mute max-[760px]:text-[16px]">
        这里只显示当前登录账号自己的订单。待支付订单可以取消，取消后库存会加回去。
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
        <h2 class="m-0 text-[28px] font-semibold tracking-tight max-[760px]:text-[24px]">订单列表</h2>
        <div class="flex flex-wrap items-center gap-3">
          <select
            v-model="status"
            class="h-10 rounded-full border border-line bg-white px-4 text-[14px] text-ink outline-none"
            @change="onFilterChange"
          >
            <option value="">全部状态</option>
            <option value="10">待支付</option>
            <option value="40">已取消</option>
          </select>
          <button
            class="h-10 shrink-0 cursor-pointer rounded-full border-0 bg-[#e8e8ed] px-5 text-[14px] text-ink disabled:cursor-not-allowed disabled:opacity-40"
            type="button"
            :disabled="listLoading"
            @click="loadList"
          >
            刷新
          </button>
        </div>
      </div>

      <div v-if="listLoading" class="rounded-[28px] bg-white px-8 py-20 text-center">
        <div class="mx-auto mb-4 h-8 w-8 animate-pulse rounded-full bg-[#e8e8ed]"></div>
        <p class="m-0 text-[17px] text-mute">正在载入订单…</p>
      </div>

      <div v-else-if="listError" class="rounded-[28px] bg-white px-8 py-20 text-center">
        <p class="m-0 text-[21px] font-semibold text-ink">订单列表没能载入</p>
        <p class="mx-auto mt-2 mb-0 max-w-[26em] text-[15px] text-danger">{{ listError }}</p>
      </div>

      <div v-else-if="isEmpty" class="rounded-[28px] bg-white px-8 py-20 text-center">
        <p class="m-0 text-[21px] font-semibold text-ink">还没有订单</p>
        <p class="mx-auto mt-2 mb-0 max-w-[24em] text-[15px] text-mute">提交订单后，会出现在这里。</p>
        <router-link
          to="/cart"
          class="mt-6 inline-flex h-11 items-center rounded-full bg-brand px-6 text-[15px] text-white no-underline"
        >
          去购物车
        </router-link>
      </div>

      <template v-else>
        <ul class="m-0 flex list-none flex-col gap-4 p-0">
          <li
            v-for="item in records"
            :key="item.id"
            class="rounded-[22px] border border-[#ececf0] bg-white px-6 py-6"
          >
            <div class="flex items-start justify-between gap-4 max-[760px]:flex-col">
              <div class="min-w-0">
                <div class="text-[20px] font-semibold tracking-tight text-ink">{{ item.orderNo }}</div>
                <div class="mt-2 text-[14px] text-mute">
                  {{ item.statusText || '待支付' }} · {{ formatTime(item.createdAt) }} · 共 {{ item.totalQuantity }} 件
                </div>
              </div>
              <div class="flex shrink-0 flex-col items-end gap-3 max-[760px]:w-full max-[760px]:items-stretch">
                <div class="text-[18px] font-semibold text-ink">{{ formatMoney(item.totalAmount) }}</div>
                <div class="flex flex-wrap gap-2">
                  <router-link
                    :to="`/orders/${item.id}`"
                    class="inline-flex h-10 items-center rounded-full bg-brand px-4 text-[14px] text-white no-underline"
                  >
                    查看
                  </router-link>
                  <button
                    v-if="item.status === 10"
                    class="h-10 min-w-[72px] cursor-pointer rounded-full border border-[#f0c7c7] bg-[#fff5f5] px-4 text-[14px] text-danger disabled:cursor-not-allowed disabled:opacity-40"
                    type="button"
                    :disabled="saving"
                    @click="onCancel(item)"
                  >
                    取消
                  </button>
                </div>
              </div>
            </div>
          </li>
        </ul>

        <div class="mt-5 flex flex-wrap items-center justify-between gap-3">
          <p class="m-0 text-[14px] text-mute">共 {{ total }} 条，每页 {{ size }} 条</p>
          <div class="flex flex-wrap items-center gap-3">
            <button
              class="h-10 min-w-[88px] cursor-pointer rounded-full border-0 bg-[#e8e8ed] px-5 text-[14px] text-ink disabled:cursor-not-allowed disabled:opacity-40"
              type="button"
              :disabled="!hasPrev || listLoading"
              @click="prevPage"
            >
              上一页
            </button>
            <span class="min-w-[88px] text-center text-[14px] text-ink">第 {{ page }} / {{ pageCount }} 页</span>
            <button
              class="h-10 min-w-[88px] cursor-pointer rounded-full border-0 bg-[#e8e8ed] px-5 text-[14px] text-ink disabled:cursor-not-allowed disabled:opacity-40"
              type="button"
              :disabled="!hasNext || listLoading"
              @click="nextPage"
            >
              下一页
            </button>
          </div>
        </div>
      </template>
    </div>
  </main>
</template>
