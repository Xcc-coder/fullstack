<script setup>
// 用户管理页。需要 user:list 才能打开。
// 新增、修改、删除按钮继续按 user:create / user:update / user:delete 显示。
// 返回结果不含密码。修改时密码留空表示不改密码。
import { computed, onMounted, ref, watch } from 'vue'
import { storeToRefs } from 'pinia'
import { useUserAdminStore } from '../stores/userAdmin.js'
import { useAuthStore } from '../stores/auth.js'

const store = useUserAdminStore()
const auth = useAuthStore()
const {
  users,
  roleOptions,
  selected,
  listLoading,
  listError,
  saving,
  lastSuccess,
  lastError,
  lastErrorStatus,
  isEmpty,
} = storeToRefs(store)

// 和后端 @RequirePermission 使用同一套编码。没有对应权限时，表单或删除按钮不渲染。
const canCreate = computed(() => auth.hasPermission('user:create'))
const canUpdate = computed(() => auth.hasPermission('user:update'))
const canDelete = computed(() => auth.hasPermission('user:delete'))

// 新增表单。roleIds 里放角色主键，提交时整份交给后端。
const createUsername = ref('')
const createPassword = ref('')
const createRoleIds = ref([])

// 修改表单。选中用户变化时，下面的 watch 会回填。
const editUsername = ref('')
const editPassword = ref('')
const editRoleIds = ref([])

// 点左侧用户后，把用户名和当前角色填进修改表单。密码每次都清空，避免把旧输入误提交。
watch(selected, (value) => {
  editUsername.value = value && value.username ? value.username : ''
  editPassword.value = ''
  editRoleIds.value = value && Array.isArray(value.roles)
    ? value.roles.map((item) => item.id)
    : []
})

/**
 * 把用户的角色拼成「管理员、只读访客」这种可读文本。
 *
 * @param {any} user
 * @returns {string}
 */
function roleText(user) {
  if (!user || !Array.isArray(user.roles) || user.roles.length === 0) {
    return '未分配角色'
  }
  return user.roles.map((item) => item.name || item.code).join('、')
}

/**
 * 勾选或取消一个角色 id。
 * 不用 v-model 直接绑数组，是为了在 :checked 和提交用的 id 列表之间自己维护一份结果。
 *
 * @param {import('vue').Ref<number[]>} listRef 要改的 id 列表
 * @param {number} id 角色主键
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

/** 提交新增。成功后清空表单；失败时保留输入，方便改完再提交。 */
async function onCreate() {
  try {
    await store.create({
      username: createUsername.value,
      password: createPassword.value,
      roleIds: createRoleIds.value,
    })
    createUsername.value = ''
    createPassword.value = ''
    createRoleIds.value = []
  } catch {
    // 错误已经写进 store。
  }
}

/** 提交修改。成功后重新拉 /me，因为可能改了当前登录账号的名字或角色。 */
async function onUpdate() {
  if (!selected.value) {
    return
  }
  try {
    await store.update({
      id: selected.value.id,
      username: editUsername.value,
      password: editPassword.value,
      roleIds: editRoleIds.value,
    })
    editPassword.value = ''
    // 改完用户名或角色后，当前登录账号的顶栏和按钮可能已经变化，立刻重新拉 /me。
    await auth.loadMe()
  } catch {
    // 同上。
  }
}

/**
 * 删除前先确认。后端还会拒绝：删除当前登录账号、删除最后一个管理员。
 *
 * @param {any} user
 */
async function onDelete(user) {
  if (!user || user.id == null) {
    return
  }
  const confirmed = window.confirm(`确定删除用户 ${user.username} 吗？删除后这个账号不能再登录。`)
  if (!confirmed) {
    return
  }
  try {
    await store.remove(user.id)
  } catch {
    // 同上。
  }
}

// 先拉角色选项，再拉用户列表。修改表单要用角色选项回填勾选框。
onMounted(async () => {
  await store.loadRoleOptions()
  await store.loadList()
})
</script>

<template>
  <main class="overflow-x-visible bg-canvas pb-24">
    <section class="mx-auto w-[min(1080px,calc(100%-48px))] pt-16 pb-12 text-center max-[760px]:w-[min(1080px,calc(100%-32px))] max-[760px]:pt-10 max-[760px]:pb-8">
      <p class="mb-3 text-[19px] text-mute max-[760px]:text-[15px]">miniShop</p>
      <h1 class="m-0 text-[56px] leading-[1.05] font-semibold tracking-[-0.03em] text-ink max-[760px]:text-[40px]">用户</h1>
      <p class="mx-auto mt-4 mb-0 max-w-[32em] text-[19px] leading-relaxed text-mute max-[760px]:text-[16px]">
        在这里维护登录账号，并给用户分配角色。接口不会返回密码。只读访客没有这些权限。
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
          <h2 class="m-0 text-[24px] font-semibold tracking-tight">全部用户</h2>
          <button
            class="h-8 cursor-pointer rounded-full border-0 bg-[#e8e8ed] px-3 text-[13px] text-ink"
            type="button"
            @click="store.loadList"
          >
            刷新
          </button>
        </div>
        <p v-if="listLoading" class="m-0 text-[15px] text-mute">正在加载用户列表…</p>
        <p v-else-if="listError" class="m-0 text-[15px] text-[#b42318]">{{ listError }}</p>
        <p v-else-if="isEmpty" class="m-0 text-[15px] text-mute">还没有用户。</p>
        <ul v-else class="m-0 flex list-none flex-col gap-3 p-0">
          <li
            v-for="item in users"
            :key="item.id"
            class="rounded-[18px] bg-canvas px-5 py-4"
          >
            <div class="flex items-start justify-between gap-3">
              <button
                class="min-w-0 flex-1 cursor-pointer border-0 bg-transparent p-0 text-left"
                type="button"
                @click="store.selectUser(item)"
              >
                <div class="text-[16px] font-semibold text-ink">{{ item.username }}</div>
                <div class="mt-1 text-[13px] text-mute">id={{ item.id }} · {{ roleText(item) }}</div>
              </button>
              <button
                v-if="canDelete"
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
          <h2 class="m-0 text-[24px] font-semibold tracking-tight">修改用户</h2>
          <p class="mt-2 mb-6 text-[15px] leading-relaxed text-mute">先在左侧点一个用户。密码留空表示不修改。角色勾选提交的是完整结果。</p>
          <p v-if="!selected" class="m-0 text-[15px] text-mute">尚未选择用户。</p>
          <form v-else class="flex flex-col gap-4" @submit.prevent="onUpdate">
            <label class="flex flex-col gap-2 text-[13px] text-mute">
              登录名
              <input
                v-model="editUsername"
                class="h-11 rounded-[14px] border-0 bg-canvas px-4 text-[16px] text-ink outline-none"
                type="text"
                maxlength="50"
              >
            </label>
            <label class="flex flex-col gap-2 text-[13px] text-mute">
              新密码
              <input
                v-model="editPassword"
                class="h-11 rounded-[14px] border-0 bg-canvas px-4 text-[16px] text-ink outline-none"
                type="password"
                maxlength="50"
                placeholder="不改密码请留空"
              >
            </label>
            <div>
              <p class="mt-0 mb-2 text-[13px] text-mute">角色</p>
              <label
                v-for="role in roleOptions"
                :key="role.id"
                class="mb-2 flex items-center gap-2 text-[15px] text-ink"
              >
                <input
                  type="checkbox"
                  :checked="editRoleIds.includes(role.id)"
                  @change="toggleId(editRoleIds, role.id)"
                >
                {{ role.name }}（{{ role.code }}）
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
          <h2 class="m-0 text-[24px] font-semibold tracking-tight">新增用户</h2>
          <p class="mt-2 mb-6 text-[15px] leading-relaxed text-mute">密码至少 6 位。创建成功后，可以用这个账号登录。</p>
          <form class="flex flex-col gap-4" @submit.prevent="onCreate">
            <label class="flex flex-col gap-2 text-[13px] text-mute">
              登录名
              <input
                v-model="createUsername"
                class="h-11 rounded-[14px] border-0 bg-canvas px-4 text-[16px] text-ink outline-none"
                type="text"
                maxlength="50"
              >
            </label>
            <label class="flex flex-col gap-2 text-[13px] text-mute">
              密码
              <input
                v-model="createPassword"
                class="h-11 rounded-[14px] border-0 bg-canvas px-4 text-[16px] text-ink outline-none"
                type="password"
                maxlength="50"
              >
            </label>
            <div>
              <p class="mt-0 mb-2 text-[13px] text-mute">角色</p>
              <label
                v-for="role in roleOptions"
                :key="`create-${role.id}`"
                class="mb-2 flex items-center gap-2 text-[15px] text-ink"
              >
                <input
                  type="checkbox"
                  :checked="createRoleIds.includes(role.id)"
                  @change="toggleId(createRoleIds, role.id)"
                >
                {{ role.name }}（{{ role.code }}）
              </label>
            </div>
            <button
              class="h-11 cursor-pointer rounded-full border-0 bg-ink px-5 text-[15px] text-white disabled:opacity-40"
              type="submit"
              :disabled="saving"
            >
              {{ saving ? '提交中…' : '创建用户' }}
            </button>
          </form>
        </section>
      </div>
    </div>
  </main>
</template>
