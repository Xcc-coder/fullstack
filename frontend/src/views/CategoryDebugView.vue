<script setup>
// 分类调试首页。数据来自 Pinia，请求来自 axios 封装。
// 按钮按登录后的权限显示：没有 category:delete 就看不到删除，避免只读账号误点。
// 即使有人绕过页面直接调接口，后端仍会返回 403。
// 分类下还有未删除商品时，删除接口返回 400，页面会显示「该分类下还有商品，不能删除」。
import { computed, onMounted, ref, watch } from 'vue'
import { storeToRefs } from 'pinia'
import { useLocalStorage } from '@vueuse/core'
import { useCategoryStore } from '../stores/category.js'
import { useAuthStore } from '../stores/auth.js'

const store = useCategoryStore()
const auth = useAuthStore()
const {
  categories,
  selected,
  listLoading,
  listError,
  detailLoading,
  detailError,
  saving,
  lastSuccess,
  lastError,
  lastErrorStatus,
  lastErrorBody,
  isEmpty,
} = storeToRefs(store)

// 和后端 @RequirePermission 使用同一套编码。
const canList = computed(() => auth.hasPermission('category:list'))
const canGet = computed(() => auth.hasPermission('category:get'))
const canCreate = computed(() => auth.hasPermission('category:create'))
const canUpdate = computed(() => auth.hasPermission('category:update'))
const canDelete = computed(() => auth.hasPermission('category:delete'))

// 记住上次查询的 id，刷新页面后还在。这是 @vueuse/core 的本地存储，不发请求。
const queryId = useLocalStorage('minishop-last-category-id', '')
const createName = ref('')
const editName = ref('')

watch(selected, (value) => {
  editName.value = value && value.name ? value.name : ''
  if (value && value.id != null) {
    queryId.value = String(value.id)
  }
})

/** 按输入框里的 id 查询分类详情。空值不发请求。 */
async function loadDetailByInput() {
  const id = String(queryId.value).trim()
  if (!id) {
    return
  }
  await store.loadDetail(id)
}

/** 提交新增分类。成功后清空输入框。 */
async function onCreate() {
  try {
    await store.create(createName.value)
    createName.value = ''
  } catch {
    // 错误已经写进 store，这里不用再处理。
  }
}

/** 保存当前选中分类的新名称。 */
async function onUpdate() {
  try {
    await store.updateSelected(editName.value)
  } catch {
    // 同上。
  }
}

/**
 * 确认后删除分类。分类下还有商品时，后端会返回 400，页面显示失败原因。
 *
 * @param {number|null|undefined} id 列表按钮传入的分类 id；详情区删除时可以不传，改用当前选中项
 */
async function onDelete(id) {
  const targetId = id != null ? id : selected.value && selected.value.id
  if (targetId == null) {
    return
  }
  const confirmed = window.confirm(`确定删除分类 ${targetId} 吗？如果这个分类下还有商品，后端会拒绝删除。`)
  if (!confirmed) {
    return
  }
  try {
    await store.remove(targetId)
  } catch {
    // 同上。
  }
}

onMounted(() => {
  // 没有列表权限时不要发请求，页面直接提示，避免一进来就出现 403。
  if (canList.value) {
    store.loadList()
  }
})
</script>

<template>
  <!-- overflow-x-visible：不要靠裁切把超宽输入框藏起来。控件自己按 border-box 收进卡片。 -->
  <main class="overflow-x-visible bg-canvas pb-24">
    <section class="mx-auto w-[min(1080px,calc(100%-48px))] pt-16 pb-12 text-center max-[760px]:w-[min(1080px,calc(100%-32px))] max-[760px]:pt-10 max-[760px]:pb-8">
      <p class="mb-3 text-[19px] text-mute max-[760px]:text-[15px]">miniShop</p>
      <h1 class="m-0 text-[56px] leading-[1.05] font-semibold tracking-[-0.03em] text-ink max-[760px]:text-[40px]">商品分类</h1>
      <p class="mx-auto mt-4 mb-0 max-w-[28em] text-[19px] leading-relaxed text-mute max-[760px]:text-[16px]">
        浏览现有分类。有对应权限时，才显示新增、修改、删除。分类下还有商品时不能删除。
      </p>
    </section>

    <div class="mx-auto w-[min(1080px,calc(100%-48px))] max-[760px]:w-[min(1080px,calc(100%-32px))]">
      <p v-if="lastSuccess" class="mb-6 text-center text-[15px] text-mute">{{ lastSuccess }}</p>

      <div v-if="lastError" class="mb-8 text-center">
        <p class="m-0 text-[15px] text-danger">
          {{ lastErrorStatus === 403 ? '当前角色不能做这个操作' : '操作没有完成' }}
          <span v-if="lastErrorStatus !== null">（HTTP {{ lastErrorStatus }}）</span>
          ：{{ lastError }}
        </p>
        <pre v-if="lastErrorBody" class="mx-auto mt-3 max-w-[640px] overflow-auto whitespace-pre-wrap rounded-2xl bg-white px-4 py-3 text-left text-[12px] text-mute">{{ lastErrorBody }}</pre>
      </div>

      <!-- 两列都允许收缩到 0，避免内容把格子撑破。窄屏改成单列。 -->
      <div class="grid grid-cols-2 items-start gap-8 max-[900px]:grid-cols-1">
        <section class="min-w-0">
          <div class="mb-5 flex items-end justify-between gap-4">
            <h2 class="m-0 text-[28px] font-semibold tracking-tight max-[760px]:text-[24px]">全部分类</h2>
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
            <p class="m-0 text-[21px] font-semibold text-ink">不能查看分类列表</p>
            <p class="mx-auto mt-2 mb-0 max-w-[26em] text-[15px] text-mute">当前角色没有 category:list 权限。可以到「权限」页查看自己有哪些权限。</p>
          </div>

          <div v-else-if="listLoading" class="rounded-[28px] bg-white px-8 py-20 text-center">
            <div class="mx-auto mb-4 h-8 w-8 animate-pulse rounded-full bg-[#e8e8ed]"></div>
            <p class="m-0 text-[17px] text-mute">正在载入分类…</p>
          </div>

          <div v-else-if="listError" class="rounded-[28px] bg-white px-8 py-20 text-center">
            <p class="m-0 text-[21px] font-semibold text-ink">列表没能载入</p>
            <p class="mx-auto mt-2 mb-0 max-w-[26em] text-[15px] text-danger">{{ listError }}</p>
          </div>

          <div v-else-if="isEmpty" class="rounded-[28px] bg-white px-8 py-20 text-center">
            <p class="m-0 text-[21px] font-semibold text-ink">还没有分类</p>
            <p class="mx-auto mt-2 mb-0 max-w-[24em] text-[15px] text-mute">
              {{ canCreate ? '在右侧写一个名称，新增后会出现在这里。' : '当前角色只能查看，不能新增分类。' }}
            </p>
          </div>

          <ul v-else class="m-0 flex list-none flex-col gap-4 p-0">
            <li
              v-for="item in categories"
              :key="item.id"
              class="min-w-0 overflow-visible rounded-[22px] border bg-white px-6 py-6"
              :class="selected && selected.id === item.id ? 'border-brand bg-[#f5f9ff]' : 'border-[#ececf0]'"
            >
              <div class="flex items-center justify-between gap-5 max-[760px]:flex-col max-[760px]:items-stretch">
                <button
                  class="min-w-0 flex-1 cursor-pointer border-0 bg-transparent p-0 text-left"
                  type="button"
                  :disabled="!canGet"
                  @click="canGet && store.loadDetail(item.id)"
                >
                  <div class="truncate text-[22px] font-semibold tracking-tight text-ink">{{ item.name }}</div>
                  <div class="mt-1.5 text-[13px] text-mute">编号 {{ item.id }} · {{ item.updatedAt || '尚无更新时间' }}</div>
                </button>
                <div class="flex shrink-0 gap-2 max-[760px]:w-full">
                  <button
                    v-if="canGet"
                    class="h-10 min-w-[76px] flex-1 cursor-pointer rounded-full border-0 bg-ink px-4 text-[14px] text-white max-[760px]:flex-1"
                    type="button"
                    @click="store.loadDetail(item.id)"
                  >
                    查看
                  </button>
                  <button
                    v-if="canDelete"
                    class="h-10 min-w-[76px] flex-1 cursor-pointer rounded-full border border-[#f0c7c7] bg-[#fff5f5] px-4 text-[14px] text-danger disabled:cursor-not-allowed disabled:opacity-40"
                    type="button"
                    :disabled="saving"
                    @click="onDelete(item.id)"
                  >
                    删除
                  </button>
                </div>
              </div>
            </li>
          </ul>
        </section>

        <aside class="flex min-w-0 flex-col gap-6">
          <section v-if="canCreate" class="min-w-0 overflow-visible rounded-[28px] bg-white px-7 py-8 max-[760px]:px-5">
            <h2 class="m-0 text-[24px] font-semibold tracking-tight">新增分类</h2>
            <p class="mt-2 mb-6 text-[15px] leading-relaxed text-mute">写一个名称即可。空白或超过 50 个字时，页面会提示原因。</p>
            <label class="mb-2 block text-[13px] text-mute" for="create-name">分类名</label>
            <!-- 输入框单独占满一行，不和按钮挤在一起。 -->
            <input
              id="create-name"
              v-model="createName"
              class="mb-5 block h-12 w-full rounded-2xl border border-line bg-[#fbfbfd] px-4 text-[17px] text-ink outline-none focus:border-brand"
              maxlength="50"
              placeholder="例如：家居日用"
            />
            <button
              class="h-11 w-full cursor-pointer rounded-full border-0 bg-brand px-5 text-[15px] text-white disabled:cursor-not-allowed disabled:opacity-40 min-[480px]:w-auto"
              type="button"
              :disabled="saving"
              @click="onCreate"
            >
              新增
            </button>
          </section>

          <section v-if="canGet" class="min-w-0 overflow-visible rounded-[28px] bg-white px-7 py-8 max-[760px]:px-5">
            <h2 class="m-0 text-[24px] font-semibold tracking-tight">分类详情</h2>
            <p class="mt-2 mb-6 text-[15px] leading-relaxed text-mute">输入编号查看一条分类。找不到时会给出说明。</p>

            <label class="mb-2 block text-[13px] text-mute" for="query-id">分类编号</label>
            <!-- 编号输入和查询按钮上下排列，避免窄列里互相挤压、裁掉圆角。 -->
            <input
              id="query-id"
              v-model="queryId"
              class="mb-3 block h-12 w-full rounded-2xl border border-line bg-[#fbfbfd] px-4 text-[17px] text-ink outline-none focus:border-brand"
              inputmode="numeric"
              placeholder="例如：3"
            />
            <button
              class="mb-7 h-11 w-full cursor-pointer rounded-full border-0 bg-[#e8e8ed] px-5 text-[15px] text-ink disabled:cursor-not-allowed disabled:opacity-40 min-[480px]:w-auto"
              type="button"
              :disabled="detailLoading"
              @click="loadDetailByInput"
            >
              查询
            </button>

            <div v-if="detailLoading" class="rounded-[20px] bg-canvas px-5 py-12 text-center">
              <div class="mx-auto mb-3 h-7 w-7 animate-pulse rounded-full bg-[#e8e8ed]"></div>
              <p class="m-0 text-[15px] text-mute">正在载入详情…</p>
            </div>
            <div v-else-if="detailError" class="rounded-[20px] bg-canvas px-5 py-12 text-center">
              <p class="m-0 text-[17px] font-semibold text-ink">没有这条分类</p>
              <p class="mt-2 mb-0 text-[15px] text-danger">{{ detailError }}</p>
            </div>
            <div v-else-if="!selected" class="rounded-[20px] bg-canvas px-5 py-12 text-center">
              <div class="mx-auto mb-4 h-12 w-12 rounded-full bg-white"></div>
              <p class="m-0 text-[17px] font-semibold text-ink">尚未选择分类</p>
              <p class="mx-auto mt-2 mb-0 max-w-[18em] text-[15px] text-mute">点左侧卡片，或在上方输入编号后查询。</p>
            </div>
            <div v-else>
              <p class="mt-0 mb-1 text-[13px] text-mute">编号 {{ selected.id }}</p>
              <p class="mt-0 mb-5 text-[28px] leading-tight font-semibold tracking-tight">{{ selected.name }}</p>
              <dl class="mb-6 grid grid-cols-[72px_1fr] gap-y-2 text-[14px]">
                <dt class="text-mute">创建</dt>
                <dd class="m-0">{{ selected.createdAt || '—' }}</dd>
                <dt class="text-mute">更新</dt>
                <dd class="m-0">{{ selected.updatedAt || '—' }}</dd>
                <dt class="text-mute">状态</dt>
                <dd class="m-0">{{ selected.deleted === 0 ? '未删除' : '已删除' }}</dd>
              </dl>
              <template v-if="canUpdate">
                <label class="mb-2 block text-[13px] text-mute" for="edit-name">修改名称</label>
                <input
                  id="edit-name"
                  v-model="editName"
                  class="mb-5 block h-12 w-full rounded-2xl border border-line bg-[#fbfbfd] px-4 text-[17px] text-ink outline-none focus:border-brand"
                  maxlength="50"
                />
              </template>
              <div v-if="canUpdate || canDelete" class="flex flex-wrap gap-2">
                <button
                  v-if="canUpdate"
                  class="h-11 min-w-[120px] flex-1 cursor-pointer rounded-full border-0 bg-brand px-5 text-[15px] text-white disabled:cursor-not-allowed disabled:opacity-40"
                  type="button"
                  :disabled="saving"
                  @click="onUpdate"
                >
                  保存修改
                </button>
                <button
                  v-if="canDelete"
                  class="h-11 min-w-[120px] flex-1 cursor-pointer rounded-full border border-[#f0c7c7] bg-[#fff5f5] px-5 text-[15px] text-danger disabled:cursor-not-allowed disabled:opacity-40"
                  type="button"
                  :disabled="saving"
                  @click="onDelete(selected.id)"
                >
                  删除
                </button>
              </div>
              <p v-if="!canUpdate && !canDelete" class="mt-0 mb-0 text-[15px] text-mute">当前角色只能查看这条分类，不能修改或删除。</p>
            </div>
          </section>
        </aside>
      </div>
    </div>
  </main>
</template>
