<script setup>
// 商品页：分页列表 + 详情 + 新增 + 修改 + 删除。
// 调用 GET /api/products/list、GET /api/products/get、GET /api/categories/list、
// POST /api/products/create、POST /api/products/update、POST /api/products/delete。
// 列表按页显示。可按分类筛选，也可按商品名搜索。分类下拉仍用全量分类列表。
// 列表和详情优先显示接口返回的 categoryName。
// 列表刷新后会显示本次来自「缓存」还是「数据库」，用来验证 Redis 是否命中。
// 按钮按登录后的权限显示：只读账号看不到修改、删除和提交。
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { storeToRefs } from 'pinia'
import { useProductStore } from '../stores/product.js'
import { useAuthStore } from '../stores/auth.js'
import { useCartStore } from '../stores/cart.js'

const store = useProductStore()
const auth = useAuthStore()
const cart = useCartStore()
const { saving: cartSaving, lastError: cartError, lastSuccess: cartSuccess } = storeToRefs(cart)
const canList = computed(() => auth.hasPermission('product:list'))
const canGet = computed(() => auth.hasPermission('product:get'))
const canCreate = computed(() => auth.hasPermission('product:create'))
const canUpdate = computed(() => auth.hasPermission('product:update'))
const canDelete = computed(() => auth.hasPermission('product:delete'))
const canListCategories = computed(() => auth.hasPermission('category:list'))
const {
  categories,
  categoriesLoading,
  categoriesError,
  products,
  listLoading,
  listError,
  filterCategoryId,
  filterKeyword,
  page,
  size,
  total,
  fromCache,
  pageCount,
  hasPrev,
  hasNext,
  saving,
  created,
  editing,
  selected,
  detailLoading,
  detailError,
  lastError,
  lastErrorStatus,
  lastErrorBody,
  lastSuccess,
  isEmpty,
} = storeToRefs(store)

// 搜索框里正在输入的文字。点「搜索」后才会写进 store.filterKeyword 并请求列表。
const keywordInput = ref('')

// 表单本地状态。提交时再转成后端需要的数字类型。
const form = reactive({
  categoryId: '',
  name: '',
  price: '',
  stock: '0',
  status: '1',
})

/**
 * 提交搜索。空关键字等于查看当前分类下的全部商品。
 */
async function onSearch() {
  await store.searchByKeyword(keywordInput.value)
}

/**
 * 清空搜索框，并重新拉未搜索的列表。
 */
async function onClearSearch() {
  keywordInput.value = ''
  await store.searchByKeyword('')
}

/**
 * 把当前商品值填进表单。下拉和输入都用字符串，和 v-model 保持一致。
 *
 * @param {object|null} product 要回填的商品；取消修改时传 null 清空
 */
function fillForm(product) {
  // 把当前商品值填进表单。下拉和输入都用字符串，和 v-model 保持一致。
  form.categoryId = product && product.categoryId != null ? String(product.categoryId) : ''
  form.name = product && product.name ? product.name : ''
  form.price = product && product.price != null ? String(product.price) : ''
  form.stock = product && product.stock != null ? String(product.stock) : '0'
  form.status = product && product.status != null ? String(product.status) : '1'
}

/**
 * 把接口时间里的 T 换成空格，读起来更清楚。
 *
 * @param {string|null|undefined} value 接口返回的时间
 */
function formatTime(value) {
  // 接口返回的时间通常是 2026-12-16T23:00:00。展示时把中间的 T 换成空格，读起来更清楚。
  if (!value) {
    return '—'
  }
  return String(value).replace('T', ' ')
}

/**
 * 查看商品详情，并滚到详情区。
 *
 * @param {{id:number}} item 列表里点中的商品
 */
async function onView(item) {
  await store.loadDetail(item.id)
  // 窄屏时详情在列表下方。点查看后滚到详情区。
  const detailEl = document.getElementById('product-detail')
  if (detailEl) {
    detailEl.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }
}

/**
 * 进入修改模式，把当前值填进右侧表单。
 *
 * @param {object} item 列表里点中的商品
 */
function onEdit(item) {
  store.startEdit(item)
  fillForm(item)
  // 窄屏时表单在列表下方。点修改后滚到表单，当前值已经填好。
  const formEl = document.getElementById('product-form')
  if (formEl) {
    formEl.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }
}

/** 取消修改，回到新增表单。 */
function onCancelEdit() {
  store.cancelEdit()
  fillForm(null)
}

/**
 * 把上架商品加入购物车。数量先固定加 1。
 *
 * @param {{id:number, status:number}} item 列表或详情里的商品
 */
async function onAddCart(item) {
  // 只允许把上架商品加入购物车。数量固定先加 1，改数量到购物车页再做。
  if (!item || item.status !== 1) {
    return
  }
  try {
    await cart.add(item.id, 1)
  } catch {
    // 错误已经写进 cart store。
  }
}

/**
 * 确认后删除商品。成功后列表会刷新。
 *
 * @param {{id:number, name:string}} item 要删除的商品
 */
async function onDelete(item) {
  const confirmed = window.confirm(`确定删除商品 ${item.id}：${item.name} 吗？删除后列表里不会再显示它。`)
  if (!confirmed) {
    return
  }
  try {
    await store.remove(item.id)
    // 删掉的如果就是当前正在改的那条，把表单清空，避免还停在已删除的商品上。
    if (!editing.value) {
      fillForm(null)
    }
  } catch {
    // 错误已经写进 store。
  }
}

/** 提交新增或修改。数字字段在这里从字符串转成后端需要的类型。 */
async function onSubmit() {
  const payload = {
    categoryId: form.categoryId === '' ? null : Number(form.categoryId),
    name: form.name,
    price: form.price === '' ? null : Number(form.price),
    stock: form.stock === '' ? 0 : Number(form.stock),
    status: form.status === '' ? 1 : Number(form.status),
  }
  try {
    if (editing.value) {
      await store.update({
        id: editing.value.id,
        ...payload,
      })
      fillForm(null)
    } else {
      await store.create(payload)
      form.name = ''
      form.price = ''
    }
  } catch {
    // 错误已经写进 store。
  }
}

// 筛选变化后从第 1 页重新拉列表。空值表示不过滤。
watch(filterCategoryId, () => {
  store.reloadFromFirstPage()
})

onMounted(async () => {
  // 分类下拉需要 category:list。没有这个权限时，商品页仍可看列表，只是筛选项会提示分类没能载入。
  if (canListCategories.value) {
    await store.loadCategories()
  }
  if (canList.value) {
    await store.loadList()
  }
})
</script>

<template>
  <main class="overflow-x-visible bg-canvas pb-24">
    <section class="mx-auto w-[min(1080px,calc(100%-48px))] pt-16 pb-10 text-center max-[760px]:w-[min(1080px,calc(100%-32px))] max-[760px]:pt-10">
      <p class="mb-3 text-[19px] text-mute max-[760px]:text-[15px]">miniShop</p>
      <h1 class="m-0 text-[48px] leading-[1.05] font-semibold tracking-[-0.03em] text-ink max-[760px]:text-[36px]">商品</h1>
      <p class="mx-auto mt-4 mb-0 max-w-[26em] text-[18px] leading-relaxed text-mute max-[760px]:text-[16px]">
        查看商品详情。有对应权限时，才显示新增、修改、删除。
      </p>
    </section>

    <div class="mx-auto w-[min(1080px,calc(100%-48px))] max-[760px]:w-[min(1080px,calc(100%-32px))]">
      <p v-if="lastSuccess" class="mb-6 text-center text-[15px] text-mute">{{ lastSuccess }}</p>
      <p v-if="cartSuccess" class="mb-6 text-center text-[15px] text-mute">{{ cartSuccess }}</p>
      <p v-if="cartError" class="mb-6 text-center text-[15px] text-danger">{{ cartError }}</p>

      <div v-if="lastError" class="mb-8 text-center">
        <p class="m-0 text-[15px] text-danger">
          {{ lastErrorStatus === 403 ? '当前角色不能做这个操作' : '操作没有完成' }}
          <span v-if="lastErrorStatus !== null">（HTTP {{ lastErrorStatus }}）</span>
          ：{{ lastError }}
        </p>
        <pre v-if="lastErrorBody" class="mx-auto mt-3 overflow-auto whitespace-pre-wrap rounded-2xl bg-white px-4 py-3 text-left text-[12px] text-mute">{{ lastErrorBody }}</pre>
      </div>

      <div class="grid grid-cols-[minmax(0,1.15fr)_minmax(300px,0.85fr)] items-start gap-8 max-[900px]:grid-cols-1">
        <section class="min-w-0">
          <div class="mb-5 flex items-end justify-between gap-4 max-[760px]:flex-col max-[760px]:items-stretch">
            <h2 class="m-0 text-[28px] font-semibold tracking-tight max-[760px]:text-[24px]">全部商品</h2>
            <button
              v-if="canList"
              class="h-10 shrink-0 cursor-pointer rounded-full border-0 bg-[#e8e8ed] px-5 text-[14px] text-ink disabled:cursor-not-allowed disabled:opacity-40"
              type="button"
              :disabled="listLoading"
              @click="store.loadList()"
            >
              刷新
            </button>
          </div>

          <div v-if="!canList" class="rounded-[28px] bg-white px-8 py-20 text-center">
            <p class="m-0 text-[21px] font-semibold text-ink">不能查看商品列表</p>
            <p class="mx-auto mt-2 mb-0 max-w-[26em] text-[15px] text-mute">当前角色没有 product:list 权限。可以到「权限」页查看自己有哪些权限。</p>
          </div>

          <template v-else>
          <!-- 最小可验证：同一筛选再点刷新，第二次应显示「缓存」。改商品后再刷新应显示「数据库」。 -->
          <p v-if="fromCache !== null && !listLoading && !listError" class="mt-0 mb-4 text-[14px] text-mute">
            本次来自：{{ fromCache ? '缓存' : '数据库' }}
          </p>

          <label class="mb-2 block text-[13px] text-mute" for="filter-category">按分类筛选</label>
          <select
            id="filter-category"
            v-model="filterCategoryId"
            class="mb-5 block h-12 w-full rounded-2xl border border-line bg-white px-4 text-[17px] text-ink outline-none focus:border-brand"
          >
            <option value="">全部分类</option>
            <option v-for="item in categories" :key="item.id" :value="String(item.id)">
              {{ item.name }}
            </option>
          </select>

          <!-- 搜索走后端 keyword，不是只过滤当前页。空着再点搜索，等于取消关键字。 -->
          <label class="mb-2 block text-[13px] text-mute" for="filter-keyword">按商品名搜索</label>
          <form class="mb-5 flex flex-wrap gap-2" @submit.prevent="onSearch">
            <input
              id="filter-keyword"
              v-model="keywordInput"
              class="h-12 min-w-0 flex-1 rounded-2xl border border-line bg-white px-4 text-[17px] text-ink outline-none focus:border-brand"
              maxlength="50"
              placeholder="例如：鼠标"
            />
            <button
              class="h-12 min-w-[88px] cursor-pointer rounded-full border-0 bg-ink px-5 text-[14px] text-white disabled:cursor-not-allowed disabled:opacity-40"
              type="submit"
              :disabled="listLoading"
            >
              搜索
            </button>
            <button
              v-if="filterKeyword || keywordInput"
              class="h-12 min-w-[88px] cursor-pointer rounded-full border-0 bg-[#e8e8ed] px-5 text-[14px] text-ink disabled:cursor-not-allowed disabled:opacity-40"
              type="button"
              :disabled="listLoading"
              @click="onClearSearch"
            >
              清空
            </button>
          </form>

          <div v-if="listLoading" class="rounded-[28px] bg-white px-8 py-20 text-center">
            <div class="mx-auto mb-4 h-8 w-8 animate-pulse rounded-full bg-[#e8e8ed]"></div>
            <p class="m-0 text-[17px] text-mute">正在载入商品…</p>
          </div>

          <div v-else-if="listError" class="rounded-[28px] bg-white px-8 py-20 text-center">
            <p class="m-0 text-[21px] font-semibold text-ink">列表没能载入</p>
            <p class="mx-auto mt-2 mb-0 max-w-[26em] text-[15px] text-danger">{{ listError }}</p>
          </div>

          <div v-else-if="isEmpty" class="rounded-[28px] bg-white px-8 py-20 text-center">
            <p class="m-0 text-[21px] font-semibold text-ink">{{ filterKeyword ? '没有符合条件的商品' : '还没有商品' }}</p>
            <p class="mx-auto mt-2 mb-0 max-w-[24em] text-[15px] text-mute">
              {{ filterKeyword ? '换一个关键字，或点清空后再看全部。' : (canCreate ? '在右侧填写后提交，新增成功会出现在这里。' : '当前角色只能查看，不能新增商品。') }}
            </p>
          </div>

          <ul v-else class="m-0 flex list-none flex-col gap-4 p-0">
            <li
              v-for="item in products"
              :key="item.id"
              class="min-w-0 overflow-visible rounded-[22px] border bg-white px-6 py-6"
              :class="(editing && editing.id === item.id) || (selected && selected.id === item.id) ? 'border-brand' : 'border-[#ececf0]'"
            >
              <div class="flex items-start justify-between gap-4 max-[760px]:flex-col">
                <div class="min-w-0">
                  <div class="text-[22px] font-semibold tracking-tight text-ink">{{ item.name }}</div>
                  <div class="mt-2 text-[14px] text-mute">
                    {{ store.displayCategoryName(item) }} · ¥ {{ item.price }} · 库存 {{ item.stock }} · {{ item.status === 1 ? '上架' : '下架' }}
                  </div>
                </div>
                <div class="flex shrink-0 gap-2 max-[760px]:w-full">
                  <button
                    v-if="canGet"
                    class="h-10 min-w-[72px] flex-1 cursor-pointer rounded-full border-0 bg-[#e8e8ed] px-4 text-[14px] text-ink"
                    type="button"
                    @click="onView(item)"
                  >
                    查看
                  </button>
                  <button
                    v-if="item.status === 1"
                    class="h-10 min-w-[96px] flex-1 cursor-pointer rounded-full border-0 bg-brand px-4 text-[14px] text-white disabled:cursor-not-allowed disabled:opacity-40"
                    type="button"
                    :disabled="cartSaving"
                    @click="onAddCart(item)"
                  >
                    加入购物车
                  </button>
                  <button
                    v-if="canUpdate"
                    class="h-10 min-w-[72px] flex-1 cursor-pointer rounded-full border-0 bg-ink px-4 text-[14px] text-white"
                    type="button"
                    @click="onEdit(item)"
                  >
                    修改
                  </button>
                  <button
                    v-if="canDelete"
                    class="h-10 min-w-[76px] flex-1 cursor-pointer rounded-full border border-[#f0c7c7] bg-[#fff5f5] px-4 text-[14px] text-danger disabled:cursor-not-allowed disabled:opacity-40"
                    type="button"
                    :disabled="saving"
                    @click="onDelete(item)"
                  >
                    删除
                  </button>
                </div>
              </div>
            </li>
          </ul>

          <!-- 翻页条单独一行，按钮之间留空，避免挤在一起。 -->
          <div
            v-if="!listLoading && !listError"
            class="mt-5 flex flex-wrap items-center justify-between gap-3"
          >
            <p class="m-0 text-[14px] text-mute">共 {{ total }} 条，每页 {{ size }} 条</p>
            <div class="flex flex-wrap items-center gap-3">
              <button
                class="h-10 min-w-[88px] cursor-pointer rounded-full border-0 bg-[#e8e8ed] px-5 text-[14px] text-ink disabled:cursor-not-allowed disabled:opacity-40"
                type="button"
                :disabled="!hasPrev || listLoading"
                @click="store.prevPage()"
              >
                上一页
              </button>
              <span class="min-w-[88px] text-center text-[14px] text-ink">第 {{ page }} / {{ pageCount }} 页</span>
              <button
                class="h-10 min-w-[88px] cursor-pointer rounded-full border-0 bg-[#e8e8ed] px-5 text-[14px] text-ink disabled:cursor-not-allowed disabled:opacity-40"
                type="button"
                :disabled="!hasNext || listLoading"
                @click="store.nextPage()"
              >
                下一页
              </button>
            </div>
          </div>
          </template>
        </section>

        <aside class="flex min-w-0 flex-col gap-6">
          <section v-if="canGet" id="product-detail" class="min-w-0 overflow-visible rounded-[28px] bg-white px-7 py-8 max-[760px]:px-5">
            <h2 class="m-0 text-[24px] font-semibold tracking-tight">商品详情</h2>
            <p class="mt-2 mb-6 text-[15px] leading-relaxed text-mute">点列表里的「查看」，这里会显示名称、分类、价格、库存、状态和时间。</p>

            <div v-if="detailLoading" class="rounded-[20px] bg-canvas px-5 py-12 text-center">
              <div class="mx-auto mb-3 h-7 w-7 animate-pulse rounded-full bg-[#e8e8ed]"></div>
              <p class="m-0 text-[15px] text-mute">正在载入详情…</p>
            </div>
            <div v-else-if="detailError" class="rounded-[20px] bg-canvas px-5 py-12 text-center">
              <p class="m-0 text-[17px] font-semibold text-ink">没有这条商品</p>
              <p class="mt-2 mb-0 text-[15px] text-danger">{{ detailError }}</p>
            </div>
            <div v-else-if="!selected" class="rounded-[20px] bg-canvas px-5 py-12 text-center">
              <div class="mx-auto mb-4 h-12 w-12 rounded-full bg-white"></div>
              <p class="m-0 text-[17px] font-semibold text-ink">尚未选择商品</p>
              <p class="mx-auto mt-2 mb-0 max-w-[18em] text-[15px] text-mute">点左侧列表里的「查看」。</p>
            </div>
            <div v-else>
              <p class="mt-0 mb-1 text-[13px] text-mute">编号 {{ selected.id }}</p>
              <p class="mt-0 mb-5 text-[28px] leading-tight font-semibold tracking-tight">{{ selected.name }}</p>
              <dl class="grid grid-cols-[72px_1fr] gap-y-2 text-[14px]">
                <dt class="text-mute">分类</dt>
                <dd class="m-0">{{ store.displayCategoryName(selected) }}</dd>
                <dt class="text-mute">价格</dt>
                <dd class="m-0">¥ {{ selected.price }}</dd>
                <dt class="text-mute">库存</dt>
                <dd class="m-0">{{ selected.stock }}</dd>
                <dt class="text-mute">状态</dt>
                <dd class="m-0">{{ selected.status === 1 ? '上架' : '下架' }}</dd>
                <dt class="text-mute">创建</dt>
                <dd class="m-0">{{ formatTime(selected.createdAt) }}</dd>
                <dt class="text-mute">更新</dt>
                <dd class="m-0">{{ formatTime(selected.updatedAt) }}</dd>
              </dl>
              <button
                v-if="selected.status === 1"
                class="mt-6 h-11 w-full cursor-pointer rounded-full border-0 bg-brand px-5 text-[15px] text-white disabled:cursor-not-allowed disabled:opacity-40"
                type="button"
                :disabled="cartSaving"
                @click="onAddCart(selected)"
              >
                加入购物车
              </button>
            </div>
          </section>

          <section v-if="canCreate || (editing && canUpdate)" class="min-w-0 overflow-visible rounded-[28px] bg-white px-7 py-8 max-[760px]:px-5">
            <h2 class="m-0 text-[24px] font-semibold tracking-tight">{{ editing ? '修改商品' : '新增商品' }}</h2>
            <p class="mt-2 mb-6 text-[15px] leading-relaxed text-mute">
              {{ editing ? '表单已带出当前值，改完后保存。' : '选择分类，填写名称、价格和库存后提交。' }}
            </p>

            <p v-if="categoriesLoading" class="mb-6 text-center text-[15px] text-mute">正在载入分类…</p>
            <p v-else-if="categoriesError" class="mb-6 text-center text-[15px] text-danger">分类没能载入：{{ categoriesError }}</p>
            <p v-else-if="categories.length === 0" class="mb-6 text-center text-[15px] text-mute">还没有可用分类。请先到「分类」页新增一条。</p>

            <form id="product-form" class="min-w-0" @submit.prevent="onSubmit">
              <label class="mb-2 block text-[13px] text-mute" for="product-category">分类</label>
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

              <div class="flex flex-wrap gap-2">
                <button
                  v-if="editing ? canUpdate : canCreate"
                  class="h-11 min-w-[120px] flex-1 cursor-pointer rounded-full border-0 bg-brand px-5 text-[15px] text-white disabled:cursor-not-allowed disabled:opacity-40"
                  type="submit"
                  :disabled="saving"
                >
                  {{ saving ? '正在提交…' : (editing ? '保存修改' : '提交') }}
                </button>
                <button
                  v-if="editing"
                  class="h-11 min-w-[120px] flex-1 cursor-pointer rounded-full border-0 bg-[#e8e8ed] px-5 text-[15px] text-ink"
                  type="button"
                  :disabled="saving"
                  @click="onCancelEdit"
                >
                  取消
                </button>
              </div>
            </form>
          </section>

          <section v-if="created" class="mt-6 min-w-0 overflow-visible rounded-[28px] bg-white px-7 py-8 max-[760px]:px-5">
            <h2 class="m-0 text-[24px] font-semibold tracking-tight">刚新增的商品</h2>
            <p class="mt-2 mb-5 text-[15px] text-mute">下面是接口返回的结果，列表也已刷新。</p>
            <dl class="grid grid-cols-[88px_1fr] gap-y-2 text-[15px]">
              <dt class="text-mute">id</dt>
              <dd class="m-0">{{ created.id }}</dd>
              <dt class="text-mute">名称</dt>
              <dd class="m-0">{{ created.name }}</dd>
              <dt class="text-mute">分类</dt>
              <dd class="m-0">{{ store.displayCategoryName(created) }}</dd>
            </dl>
          </section>
        </aside>
      </div>
    </div>
  </main>
</template>
