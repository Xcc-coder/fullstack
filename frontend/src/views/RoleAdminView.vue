<script setup>
// 角色管理页。需要 role:list 才能打开。
// 勾选权限需要 permission:list。改完某个角色的权限后，挂着该角色的账号要刷新页面，按钮才会更新。
import { computed, onMounted, ref, watch } from 'vue'
import { storeToRefs } from 'pinia'
import { useRoleAdminStore } from '../stores/roleAdmin.js'
import { useAuthStore } from '../stores/auth.js'

const store = useRoleAdminStore()
const auth = useAuthStore()
const {
  roles,
  permissionOptions,
  selected,
  listLoading,
  listError,
  saving,
  lastSuccess,
  lastError,
  lastErrorStatus,
  isEmpty,
} = storeToRefs(store)

// 按钮显示继续跟后端权限编码对齐。没有 role:delete 就看不到删除。
const canCreate = computed(() => auth.hasPermission('role:create'))
const canUpdate = computed(() => auth.hasPermission('role:update'))
const canDelete = computed(() => auth.hasPermission('role:delete'))
const canListPermissions = computed(() => auth.hasPermission('permission:list'))

const createCode = ref('')
const createName = ref('')
const createPermissionIds = ref([])

const editName = ref('')
const editPermissionIds = ref([])

// 选中角色变化时，回填名称和当前已勾选的权限 id。编码只展示，不放进修改请求。
watch(selected, (value) => {
  editName.value = value && value.name ? value.name : ''
  editPermissionIds.value = value && Array.isArray(value.permissions)
    ? value.permissions.map((item) => item.id)
    : []
})

/**
 * 列表里不展开全部权限名，只显示数量，避免一行太长。
 *
 * @param {any} role
 * @returns {string}
 */
function permissionText(role) {
  if (!role || !Array.isArray(role.permissions) || role.permissions.length === 0) {
    return '未分配权限'
  }
  return `${role.permissions.length} 项权限`
}

/**
 * 内置角色不允许删除。页面先藏掉删除按钮，后端仍会再拦一次。
 *
 * @param {any} role
 * @returns {boolean}
 */
function isBuiltin(role) {
  return role && (role.code === 'ADMIN' || role.code === 'VIEWER')
}

/**
 * 勾选或取消一个权限 id。
 *
 * @param {import('vue').Ref<number[]>} listRef
 * @param {number} id 权限主键
 */
function toggleId(listRef, id) {
  const current = listRef.value.slice()
  const index = current.indexOf(id)
  if (index >= 0) {
    current.splice(index, 1)
  } else {
    current.push(id)
  }
  listRef.value = current
}

/** 提交新增角色。编码需大写字母开头，例如 OPS。 */
async function onCreate() {
  try {
    await store.create({
      code: createCode.value,
      name: createName.value,
      permissionIds: createPermissionIds.value,
    })
    createCode.value = ''
    createName.value = ''
    createPermissionIds.value = []
  } catch {
    // 错误已经写进 store。
  }
}

/** 提交修改。成功后立刻重拉 /me，当前账号如果挂着这个角色，按钮会马上更新。 */
async function onUpdate() {
  if (!selected.value) {
    return
  }
  try {
    await store.update({
      id: selected.value.id,
      name: editName.value,
      permissionIds: editPermissionIds.value,
    })
    // 当前账号的按钮来自 /me。改完角色权限后立刻重拉，避免自己还看到旧按钮。
    await auth.loadMe()
  } catch {
    // 同上。
  }
}

/**
 * 删除前先确认。内置角色的按钮已经隐藏；若仍有用户挂着该角色，后端会返回 400。
 *
 * @param {any} role
 */
async function onDelete(role) {
  if (!role || role.id == null) {
    return
  }
  const confirmed = window.confirm(`确定删除角色 ${role.name}（${role.code}）吗？`)
  if (!confirmed) {
    return
  }
  try {
    await store.remove(role.id)
  } catch {
    // 同上。
  }
}

onMounted(async () => {
  // 没有 permission:list 时不要去调权限列表，否则页面一进来就会 403。
  if (canListPermissions.value) {
    await store.loadPermissionOptions()
  }
  await store.loadList()
})
</script>

<template>
  <main class="overflow-x-visible bg-canvas pb-24">
    <section class="mx-auto w-[min(1080px,calc(100%-48px))] pt-16 pb-12 text-center max-[760px]:w-[min(1080px,calc(100%-32px))] max-[760px]:pt-10 max-[760px]:pb-8">
      <p class="mb-3 text-[19px] text-mute max-[760px]:text-[15px]">miniShop</p>
      <h1 class="m-0 text-[56px] leading-[1.05] font-semibold tracking-[-0.03em] text-ink max-[760px]:text-[40px]">角色</h1>
      <p class="mx-auto mt-4 mb-0 max-w-[34em] text-[19px] leading-relaxed text-mute max-[760px]:text-[16px]">
        用户挂角色，角色挂权限。改完角色权限后，相关账号刷新页面即可看到新按钮。内置 ADMIN、VIEWER 不能删除。
      </p>
    </section>

    <p
      v-if="lastSuccess"
      class="mx-auto mb-6 w-[min(1080px,calc(100%-48px))] rounded-[18px] bg-white px-5 py-4 text-[15px] text-ink max-[760px]:w-[min(1080px,calc(100%-32px))]"
    >
      {{ lastSuccess }}
    </p>
    <p
      v-if="lastError"
      class="mx-auto mb-6 w-[min(1080px,calc(100%-48px))] rounded-[18px] bg-white px-5 py-4 text-[15px] text-[#b42318] max-[760px]:w-[min(1080px,calc(100%-32px))]"
    >
      {{ lastErrorStatus ? `HTTP ${lastErrorStatus}：` : '' }}{{ lastError }}
    </p>

    <div class="mx-auto grid w-[min(1080px,calc(100%-48px))] grid-cols-2 items-start gap-8 max-[900px]:grid-cols-1 max-[760px]:w-[min(1080px,calc(100%-32px))]">
      <section class="min-w-0 overflow-visible rounded-[28px] bg-white px-7 py-8 max-[760px]:px-5">
        <div class="mb-6 flex items-center justify-between gap-3">
          <h2 class="m-0 text-[24px] font-semibold tracking-tight">全部角色</h2>
          <button
            class="h-8 cursor-pointer rounded-full border-0 bg-[#e8e8ed] px-3 text-[13px] text-ink"
            type="button"
            @click="store.loadList"
          >
            刷新
          </button>
        </div>
        <p v-if="listLoading" class="m-0 text-[15px] text-mute">正在加载角色列表…</p>
        <p v-else-if="listError" class="m-0 text-[15px] text-[#b42318]">{{ listError }}</p>
        <p v-else-if="isEmpty" class="m-0 text-[15px] text-mute">还没有角色。</p>
        <ul v-else class="m-0 flex list-none flex-col gap-3 p-0">
          <li
            v-for="item in roles"
            :key="item.id"
            class="rounded-[18px] bg-canvas px-5 py-4"
          >
            <div class="flex items-start justify-between gap-3">
              <button
                class="min-w-0 flex-1 cursor-pointer border-0 bg-transparent p-0 text-left"
                type="button"
                @click="store.selectRole(item)"
              >
                <div class="text-[16px] font-semibold text-ink">{{ item.name }}（{{ item.code }}）</div>
                <div class="mt-1 text-[13px] text-mute">id={{ item.id }} · {{ permissionText(item) }}</div>
              </button>
              <button
                v-if="canDelete && !isBuiltin(item)"
                class="h-8 shrink-0 cursor-pointer rounded-full border-0 bg-white px-3 text-[13px] text-ink disabled:opacity-40"
                type="button"
                :disabled="saving"
                @click="onDelete(item)"
              >
                删除
              </button>
            </div>
          </li>
        </ul>
      </section>

      <div class="flex min-w-0 flex-col gap-8">
        <section v-if="canUpdate" class="min-w-0 overflow-visible rounded-[28px] bg-white px-7 py-8 max-[760px]:px-5">
          <h2 class="m-0 text-[24px] font-semibold tracking-tight">修改角色</h2>
          <p class="mt-2 mb-6 text-[15px] leading-relaxed text-mute">编码创建后不能改。权限勾选提交的是完整结果。</p>
          <p v-if="!canListPermissions" class="m-0 text-[15px] text-mute">当前账号没有 permission:list，无法列出可勾选权限。</p>
          <p v-else-if="!selected" class="m-0 text-[15px] text-mute">尚未选择角色。</p>
          <form v-else class="flex flex-col gap-4" @submit.prevent="onUpdate">
            <p class="m-0 text-[13px] text-mute">编码 {{ selected.code }}</p>
            <label class="flex flex-col gap-2 text-[13px] text-mute">
              角色名
              <input
                v-model="editName"
                class="h-11 rounded-[14px] border-0 bg-canvas px-4 text-[16px] text-ink outline-none"
                type="text"
                maxlength="50"
              >
            </label>
            <div class="max-h-[360px] overflow-auto pr-1">
              <p class="mt-0 mb-2 text-[13px] text-mute">权限</p>
              <label
                v-for="item in permissionOptions"
                :key="item.id"
                class="mb-2 flex items-center gap-2 text-[15px] text-ink"
              >
                <input
                  type="checkbox"
                  :checked="editPermissionIds.includes(item.id)"
                  @change="toggleId(editPermissionIds, item.id)"
                >
                {{ item.name }}（{{ item.code }}）
              </label>
            </div>
            <button
              class="h-11 cursor-pointer rounded-full border-0 bg-ink px-5 text-[15px] text-white disabled:opacity-40"
              type="submit"
              :disabled="saving"
            >
              {{ saving ? '保存中…' : '保存修改' }}
            </button>
          </form>
        </section>

        <section v-if="canCreate" class="min-w-0 overflow-visible rounded-[28px] bg-white px-7 py-8 max-[760px]:px-5">
          <h2 class="m-0 text-[24px] font-semibold tracking-tight">新增角色</h2>
          <p class="mt-2 mb-6 text-[15px] leading-relaxed text-mute">编码用大写字母开头，例如 OPS。创建后再把角色分给用户。</p>
          <form class="flex flex-col gap-4" @submit.prevent="onCreate">
            <label class="flex flex-col gap-2 text-[13px] text-mute">
              角色编码
              <input
                v-model="createCode"
                class="h-11 rounded-[14px] border-0 bg-canvas px-4 text-[16px] text-ink outline-none"
                type="text"
                maxlength="50"
              >
            </label>
            <label class="flex flex-col gap-2 text-[13px] text-mute">
              角色名
              <input
                v-model="createName"
                class="h-11 rounded-[14px] border-0 bg-canvas px-4 text-[16px] text-ink outline-none"
                type="text"
                maxlength="50"
              >
            </label>
            <div v-if="canListPermissions" class="max-h-[280px] overflow-auto pr-1">
              <p class="mt-0 mb-2 text-[13px] text-mute">权限</p>
              <label
                v-for="item in permissionOptions"
                :key="`create-${item.id}`"
                class="mb-2 flex items-center gap-2 text-[15px] text-ink"
              >
                <input
                  type="checkbox"
                  :checked="createPermissionIds.includes(item.id)"
                  @change="toggleId(createPermissionIds, item.id)"
                >
                {{ item.name }}（{{ item.code }}）
              </label>
            </div>
            <button
              class="h-11 cursor-pointer rounded-full border-0 bg-ink px-5 text-[15px] text-white disabled:opacity-40"
              type="submit"
              :disabled="saving"
            >
              {{ saving ? '提交中…' : '创建角色' }}
            </button>
          </form>
        </section>
      </div>
    </div>
  </main>
</template>
