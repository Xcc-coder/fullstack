/**
 * 登录状态。
 * token 和 username 存在 localStorage，刷新页面后还在。
 * 退出或 401 时清掉，并回到登录页。
 */
import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { fetchMe, login as loginApi } from '../api/auth.js'

const TOKEN_KEY = 'minishop-token'
const USERNAME_KEY = 'minishop-username'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem(TOKEN_KEY) || '')
  const username = ref(localStorage.getItem(USERNAME_KEY) || '')
  const loggingIn = ref(false)
  const lastError = ref('')

  const isLoggedIn = computed(() => Boolean(token.value))

  /** 把登录结果写入内存和本地存储。 */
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
  }

  /**
   * 提交登录。成功后保存 token 和用户名。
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
      return data
    } catch (error) {
      lastError.value = error && error.message ? error.message : '登录失败'
      throw error
    } finally {
      loggingIn.value = false
    }
  }

  /**
   * 用已保存的 token 拉取当前用户。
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
    return data
  }

  return {
    token,
    username,
    loggingIn,
    lastError,
    isLoggedIn,
    login,
    loadMe,
    clearSession,
  }
})
