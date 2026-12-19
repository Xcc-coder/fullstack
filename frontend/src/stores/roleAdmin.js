/**
 * 角色管理页的状态。
 * 角色列表、全部权限点、当前选中角色都放这里。
 * 改完权限后，真正拦住接口的是后端下一次请求；页面按钮要等重新拉 /api/auth/me 才会更新。
 */
import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { listPermissions } from '../api/permissions.js'
import { createRole, deleteRole, listRoles, updateRole } from '../api/roles.js'

export const useRoleAdminStore = defineStore('roleAdmin', () => {
  // 未删除角色列表。每一项含 id、code、name、permissions。
  const roles = ref([])
  // 全部可勾选权限。来自 GET /api/permissions/list，需要 permission:list。
  const permissionOptions = ref([])
  // 当前正在修改的角色。
  const selected = ref(null)
  const listLoading = ref(false)
  const listError = ref('')
  const saving = ref(false)
  const lastSuccess = ref('')
  const lastError = ref('')
  const lastErrorStatus = ref(null)

  const isEmpty = computed(() => !listLoading.value && !listError.value && roles.value.length === 0)

  /**
   * 把失败信息记到页面顶部。
   *
   * @param {any} error
   */
  function captureError(error) {
    lastSuccess.value = ''
    lastErrorStatus.value = error && error.status != null ? error.status : null
    lastError.value = error && error.message ? error.message : '请求失败'
  }

  /**
   * 拉取角色列表。
   */
  async function loadList() {
    listLoading.value = true
    listError.value = ''
    try {
      const data = await listRoles()
      roles.value = Array.isArray(data) ? data : []
    } catch (error) {
      roles.value = []
      listError.value = error && error.message ? error.message : '角色列表加载失败'
      captureError(error)
    } finally {
      listLoading.value = false
    }
  }

  /**
   * 拉取全部权限点，供新增、修改角色时勾选。
   * 没有 permission:list 时，页面不会调用这个方法。
   */
  async function loadPermissionOptions() {
    try {
      const data = await listPermissions()
      permissionOptions.value = Array.isArray(data) ? data : []
    } catch (error) {
      permissionOptions.value = []
      captureError(error)
    }
  }

  /**
   * 选中左侧某个角色。
   *
   * @param {any} role
   */
  function selectRole(role) {
    selected.value = role
  }

  /**
   * 新增角色。code 创建后不能再改。
   *
   * @param {{ code: string, name: string, permissionIds: number[] }} payload
   */
  async function create(payload) {
    saving.value = true
    try {
      const data = await createRole(payload)
      lastSuccess.value = '角色已创建'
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
   * 修改角色名和权限。permissionIds 是修改后的完整集合。
   *
   * @param {{ id: number, name: string, permissionIds: number[] }} payload
   */
  async function update(payload) {
    saving.value = true
    try {
      const data = await updateRole(payload)
      lastSuccess.value = '角色已更新。相关账号刷新页面后，按钮会按新权限显示。'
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
   * 软删除角色。内置 ADMIN、VIEWER，以及仍有用户挂着的角色，后端会拒绝。
   *
   * @param {number} id
   */
  async function remove(id) {
    saving.value = true
    try {
      await deleteRole(id)
      lastSuccess.value = '角色已删除'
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
    loadList,
    loadPermissionOptions,
    selectRole,
    create,
    update,
    remove,
  }
})
