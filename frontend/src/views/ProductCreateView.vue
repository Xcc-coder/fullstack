<script setup>
// 商品新增页。只调用已有接口：GET /api/categories/list 和 POST /api/products/create。
// 不做商品列表、修改、删除。
import { onMounted, reactive } from 'vue'
import { storeToRefs } from 'pinia'
import { useProductStore } from '../stores/product.js'

const store = useProductStore()
const {
  categories,
  categoriesLoading,
  categoriesError,
  saving,
  created,
  lastError,
  lastErrorStatus,
  lastErrorBody,
  lastSuccess,
} = storeToRefs(store)

// 表单本地状态。提交时再转成后端需要的数字类型。
const form = reactive({
  categoryId: '',
  name: '',
  price: '',
  stock: '0',
  status: '1',
})

async function onSubmit() {
  // 下拉值是字符串，提交前转成数字，避免后端把 "3" 当类型错误。
  const payload = {
    categoryId: form.categoryId === '' ? null : Number(form.categoryId),
    name: form.name,
    price: form.price === '' ? null : Number(form.price),
    stock: form.stock === '' ? 0 : Number(form.stock),
    status: form.status === '' ? 1 : Number(form.status),
  }
  try {
    await store.create(payload)
    // 成功后清空名称和价格，分类和状态保留，方便连续录入。
    form.name = ''
    form.price = ''
  } catch {
    // 错误已经写进 store。
  }
}

onMounted(() => {
  store.loadCategories()
})
</script>

<template>
  <main class="overflow-x-visible bg-canvas pb-24">
    <section class="mx-auto w-[min(760px,calc(100%-48px))] pt-16 pb-10 text-center max-[760px]:w-[min(760px,calc(100%-32px))] max-[760px]:pt-10">
      <p class="mb-3 text-[19px] text-mute max-[760px]:text-[15px]">miniShop</p>
      <h1 class="m-0 text-[48px] leading-[1.05] font-semibold tracking-[-0.03em] text-ink max-[760px]:text-[36px]">新增商品</h1>
      <p class="mx-auto mt-4 mb-0 max-w-[26em] text-[18px] leading-relaxed text-mute max-[760px]:text-[16px]">
        选择分类，填写名称、价格和库存后提交。
      </p>
    </section>

    <div class="mx-auto w-[min(760px,calc(100%-48px))] max-[760px]:w-[min(760px,calc(100%-32px))]">
      <p v-if="lastSuccess" class="mb-6 text-center text-[15px] text-mute">{{ lastSuccess }}</p>

      <div v-if="lastError" class="mb-8 text-center">
        <p class="m-0 text-[15px] text-danger">
          操作没有完成
          <span v-if="lastErrorStatus !== null">（HTTP {{ lastErrorStatus }}）</span>
          ：{{ lastError }}
        </p>
        <pre v-if="lastErrorBody" class="mx-auto mt-3 overflow-auto whitespace-pre-wrap rounded-2xl bg-white px-4 py-3 text-left text-[12px] text-mute">{{ lastErrorBody }}</pre>
      </div>

      <section class="min-w-0 overflow-visible rounded-[28px] bg-white px-7 py-8 max-[760px]:px-5">
        <p v-if="categoriesLoading" class="mb-6 text-center text-[15px] text-mute">正在载入分类…</p>
        <p v-else-if="categoriesError" class="mb-6 text-center text-[15px] text-danger">分类没能载入：{{ categoriesError }}</p>
        <p v-else-if="categories.length === 0" class="mb-6 text-center text-[15px] text-mute">还没有可用分类。请先到「分类」页新增一条。</p>

        <form class="min-w-0" @submit.prevent="onSubmit">
          <label class="mb-2 block text-[13px] text-mute" for="product-category">分类</label>
          <!-- 下拉和输入框一样占满整行，避免右侧圆角被裁切。 -->
          <select
            id="product-category"
            v-model="form.categoryId"
            class="mb-5 block h-12 w-full rounded-2xl border border-line bg-[#fbfbfd] px-4 text-[17px] text-ink outline-none focus:border-brand"
          >
            <option value="">请选择分类</option>
            <option v-for="item in categories" :key="item.id" :value="String(item.id)">
              {{ item.name }}
            </option>
          </select>

          <label class="mb-2 block text-[13px] text-mute" for="product-name">商品名</label>
          <input
            id="product-name"
            v-model="form.name"
            class="mb-5 block h-12 w-full rounded-2xl border border-line bg-[#fbfbfd] px-4 text-[17px] text-ink outline-none focus:border-brand"
            maxlength="100"
            placeholder="例如：无线鼠标"
          />

          <label class="mb-2 block text-[13px] text-mute" for="product-price">价格</label>
          <input
            id="product-price"
            v-model="form.price"
            class="mb-5 block h-12 w-full rounded-2xl border border-line bg-[#fbfbfd] px-4 text-[17px] text-ink outline-none focus:border-brand"
            inputmode="decimal"
            placeholder="例如：99.00"
          />

          <label class="mb-2 block text-[13px] text-mute" for="product-stock">库存</label>
          <input
            id="product-stock"
            v-model="form.stock"
            class="mb-5 block h-12 w-full rounded-2xl border border-line bg-[#fbfbfd] px-4 text-[17px] text-ink outline-none focus:border-brand"
            inputmode="numeric"
            placeholder="例如：10"
          />

          <label class="mb-2 block text-[13px] text-mute" for="product-status">上架状态</label>
          <select
            id="product-status"
            v-model="form.status"
            class="mb-6 block h-12 w-full rounded-2xl border border-line bg-[#fbfbfd] px-4 text-[17px] text-ink outline-none focus:border-brand"
          >
            <option value="1">上架</option>
            <option value="0">下架</option>
          </select>

          <button
            class="h-11 w-full cursor-pointer rounded-full border-0 bg-brand px-5 text-[15px] text-white disabled:cursor-not-allowed disabled:opacity-40 min-[480px]:w-auto"
            type="submit"
            :disabled="saving"
          >
            {{ saving ? '正在提交…' : '提交' }}
          </button>
        </form>
      </section>

      <!-- 成功后展示后端返回的商品。至少能看到 id 和名称，其余字段一并列出方便对照。 -->
      <section v-if="created" class="mt-6 min-w-0 overflow-visible rounded-[28px] bg-white px-7 py-8 max-[760px]:px-5">
        <h2 class="m-0 text-[24px] font-semibold tracking-tight">刚新增的商品</h2>
        <p class="mt-2 mb-5 text-[15px] text-mute">下面是接口返回的完整结果。</p>
        <dl class="grid grid-cols-[88px_1fr] gap-y-2 text-[15px]">
          <dt class="text-mute">id</dt>
          <dd class="m-0">{{ created.id }}</dd>
          <dt class="text-mute">名称</dt>
          <dd class="m-0">{{ created.name }}</dd>
          <dt class="text-mute">分类</dt>
          <dd class="m-0">{{ created.categoryId }}</dd>
          <dt class="text-mute">价格</dt>
          <dd class="m-0">{{ created.price }}</dd>
          <dt class="text-mute">库存</dt>
          <dd class="m-0">{{ created.stock }}</dd>
          <dt class="text-mute">状态</dt>
          <dd class="m-0">{{ created.status === 1 ? '上架' : '下架' }}</dd>
        </dl>
        <pre class="mt-5 overflow-auto whitespace-pre-wrap rounded-2xl bg-canvas px-4 py-3 text-[12px] text-mute">{{ JSON.stringify(created, null, 2) }}</pre>
      </section>
    </div>
  </main>
</template>
