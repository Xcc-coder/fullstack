/**
 * 登录状态。
 * token 和 username 存在 localStorage，刷新页面后还在。
 * 角色和权限不长期落本地：刷新后重新请求 /api/auth/me，避免库里改了权限，页面还用旧按钮。
 * 退出时先请求 /api/auth/logout，让后端把当前 token 写入 Redis 黑名单，再清本地会话。
 * 401 时清掉会话，并回到登录页。
 * 403 表示已登录但没有权限，不清会话。
 */
import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { fetchMe, login as loginApi, logout as logoutApi } from '../api/auth.js'

const TOKEN_KEY = 'minishop-token'
const USERNAME_KEY = 'minishop-username'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem(TOKEN_KEY) || '')
  const username = ref(localStorage.getItem(USERNAME_KEY) || '')
  // 角色：[{ code, name }]，例如 ADMIN / 管理员。
  const roles = ref([])
  // 权限：[{ code, name }]，例如 category:delete / 删除分类。
  const permissions = ref([])
  // 刷新后先为 false。loadMe 成功后才认为角色权限已经取到。
  const meLoaded = ref(false)
  const loggingIn = ref(false)
  const loggingOut = ref(false)
  const lastError = ref('')

  const isLoggedIn = computed(() => Boolean(token.value))

  /**
   * 是否拥有某个权限编码。
   * 页面按钮、菜单都走这个方法，不要在组件里自己翻数组。
   *
   * @param {string} code 例如 category:delete
   * @returns {boolean}
   */
  function hasPermission(code) {
    if (!code) {
      return false
    }
    return permissions.value.some((item) => item && item.code === code)
  }

  /**
   * 把 /me 或登录结果里的角色、权限写入内存。
   * 缺字段时写成空数组，避免页面读 undefined。
   *
   * @param {any} data
   */
  function saveAccess(data) {
    roles.value = data && Array.isArray(data.roles) ? data.roles : []
    permissions.value = data && Array.isArray(data.permissions) ? data.permissions : []
    meLoaded.value = true
  }

  /** 把登录结果写入内存和本地存储。角色权限随后以 /me 为准。 */
  function saveSession(nextToken, nextUsername) {
    token.value = nextToken || ''
    username.value = nextUsername || ''
    if (token.value) {
      localStorage.setItem(TOKEN_KEY, token.value)
    } else {
      localStorage.removeItem(TOKEN_KEY)
    }
    if (username.value) {
      localStorage.setItem(USERNAME_KEY, username.value)
    } else {
      localStorage.removeItem(USERNAME_KEY)
    }
  }

  /** 清掉登录态。退出和 401 都会走这里。 */
  function clearSession() {
    saveSession('', '')
    roles.value = []
    permissions.value = []
    meLoaded.value = false
  }

  /**
   * 提交登录。成功后保存 token 和用户名，再拉一次 /me，确保角色权限和后端一致。
   *
   * @param {string} usernameInput
   * @param {string} passwordInput
   */
  async function login(usernameInput, passwordInput) {
    lastError.value = ''
    loggingIn.value = true
    try {
      const data = await loginApi(usernameInput, passwordInput)
      saveSession(data && data.token ? data.token : '', data && data.username ? data.username : usernameInput)
      // 登录结果里已经有 roles、permissions，先写上，页面跳转前就能用。
      saveAccess(data)
      // 再请求 /me，刷新后的恢复逻辑也走同一条，避免两套字段对不齐。
      await loadMe()
      return data
    } catch (error) {
      lastError.value = error && error.message ? error.message : '登录失败'
      throw error
    } finally {
      loggingIn.value = false
    }
  }

  /**
   * 退出登录。
   * 先尽量通知后端作废当前 token。请求失败时仍清本地会话，避免页面还停在已登录状态。
   * 如果后端没写进黑名单，旧 token 在过期前仍可能被别人拿去调接口，所以 Redis 需要保持可用。
   */
  async function logout() {
    loggingOut.value = true
    try {
      if (token.value) {
        await logoutApi()
      }
    } catch {
      // 后端失败也继续清本地。页面先回到登录态。
    } finally {
      clearSession()
      loggingOut.value = false
    }
  }

  /**
   * 用已保存的 token 拉取当前用户、角色和权限。
   * token 失效时由 axios 拦截器清会话。
   */
  async function loadMe() {
    if (!token.value) {
      return null
    }
    const data = await fetchMe()
    if (data && data.username) {
      saveSession(token.value, data.username)
    }
    saveAccess(data)
    return data
  }

  return {
    token,
    username,
    roles,
    permissions,
    meLoaded,
    loggingIn,
    loggingOut,
    lastError,
    isLoggedIn,
    hasPermission,
    login,
    logout,
    loadMe,
    clearSession,
  }
})
