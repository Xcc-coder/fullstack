/**
 * 用户管理页的状态。
 * 列表、角色选项、保存中、成功失败提示都放这里。页面只负责展示和点击。
 * axios 拦截器已经按统一返回体取出 data，这里拿到的是用户数组或用户对象，里面不含密码。
 */
import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import {
  createUser,
  deleteUser,
  listUserRoleOptions,
  listUsers,
  updateUser,
} from '../api/users.js'

export const useUserAdminStore = defineStore('userAdmin', () => {
  // 未删除用户列表。每一项含 id、username、roles。
  const users = ref([])
  // 用户表单里可勾选的角色。来自 GET /api/users/role-options。
  const roleOptions = ref([])
  // 当前正在修改的用户。点左侧某一行后写入，修改表单靠它回填。
  const selected = ref(null)
  const listLoading = ref(false)
  const listError = ref('')
  // 新增、修改、删除进行中。按钮用它禁用，避免连点提交两次。
  const saving = ref(false)
  const lastSuccess = ref('')
  const lastError = ref('')
  const lastErrorStatus = ref(null)

  // 列表请求结束、没有报错、并且一条用户都没有时，页面显示「还没有用户」。
  const isEmpty = computed(() => !listLoading.value && !listError.value && users.value.length === 0)

  /**
   * 把拦截器抛出的错误记到页面顶部。
   * 400 / 403 / 404 的 message 会直接显示出来，例如「用户名已存在」。
   *
   * @param {any} error
   */
  function captureError(error) {
    lastSuccess.value = ''
    lastErrorStatus.value = error && error.status != null ? error.status : null
    lastError.value = error && error.message ? error.message : '请求失败'
  }

  /**
   * 拉取用户列表。进入页面、增删改成功后都会调用。
   */
  async function loadList() {
    listLoading.value = true
    listError.value = ''
    try {
      const data = await listUsers()
      users.value = Array.isArray(data) ? data : []
    } catch (error) {
      users.value = []
      listError.value = error && error.message ? error.message : '用户列表加载失败'
      captureError(error)
    } finally {
      listLoading.value = false
    }
  }

  /**
   * 拉取可勾选角色。
   * 这个接口只要求 user:list，所以只有用户管理权限、没有角色管理权限时，仍然能给用户分配角色。
   */
  async function loadRoleOptions() {
    try {
      const data = await listUserRoleOptions()
      roleOptions.value = Array.isArray(data) ? data : []
    } catch (error) {
      roleOptions.value = []
      captureError(error)
    }
  }

  /**
   * 选中左侧某个用户，供右侧修改表单使用。
   *
   * @param {any} user
   */
  function selectUser(user) {
    selected.value = user
  }

  /**
   * 新增用户。成功后刷新列表，并选中刚创建的那一条。
   *
   * @param {{ username: string, password: string, roleIds: number[] }} payload
   */
  async function create(payload) {
    saving.value = true
    try {
      const data = await createUser(payload)
      lastSuccess.value = '用户已创建'
      lastError.value = ''
      lastErrorStatus.value = null
      await loadList()
      selected.value = data
      return data
    } catch (error) {
      captureError(error)
      // 继续抛出，让页面知道这次没有成功，不要清空表单。
      throw error
    } finally {
      saving.value = false
    }
  }

  /**
   * 修改用户。password 为空字符串时，后端保持原密码。
   *
   * @param {{ id: number, username: string, password: string, roleIds: number[] }} payload
   */
  async function update(payload) {
    saving.value = true
    try {
      const data = await updateUser(payload)
      lastSuccess.value = '用户已更新'
      lastError.value = ''
      lastErrorStatus.value = null
      await loadList()
      selected.value = data
      return data
    } catch (error) {
      captureError(error)
      throw error
    } finally {
      saving.value = false
    }
  }

  /**
   * 软删除用户。如果删的正是当前选中项，清空选中，避免修改表单还停在已删账号上。
   *
   * @param {number} id
   */
  async function remove(id) {
    saving.value = true
    try {
      await deleteUser(id)
      lastSuccess.value = '用户已删除'
      lastError.value = ''
      lastErrorStatus.value = null
      if (selected.value && selected.value.id === id) {
        selected.value = null
      }
      await loadList()
    } catch (error) {
      captureError(error)
      throw error
    } finally {
      saving.value = false
    }
  }

  return {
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
    loadList,
    loadRoleOptions,
    selectUser,
    create,
    update,
    remove,
  }
})
