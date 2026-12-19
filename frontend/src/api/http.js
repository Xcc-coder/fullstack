/**
 * axios 实例。分类、商品、购物车、订单、用户、角色、登录请求都从这里发出。
 *
 * baseURL 用相对路径 /api：
 * - 开发时浏览器请求当前 Vite 源，例如 http://localhost:5173/api/categories/list
 * - Vite 再把 /api 代理到 IDEA 里的 http://localhost:8080
 * - 页面代码里不要写死 127.0.0.1 或 8080
 *
 * 后端业务接口现在统一返回：
 * { code, message, data }
 * 成功 code=200。失败用 400、401、404 等。
 * 拦截器按 code 判断成败：成功把 data 交给页面，失败抛出 message。
 *
 * 登录后，请求拦截器会带上 Authorization: Bearer token。
 * 收到 401 时清掉本地 token，并回到登录页。登录接口自己返回的 401 不跳转，方便页面显示「用户名或密码错误」。
 * 收到 403 时不清会话：人已经登录，只是当前角色没有这个操作。页面显示后端 message，例如「没有权限执行此操作」。
 */
import axios from 'axios'

/** 和后端约定：成功业务码固定 200。 */
const SUCCESS_CODE = 200

/** 本地保存 token 的键，和 auth store 保持一致。 */
const TOKEN_KEY = 'minishop-token'

/**
 * 判断是不是统一返回体。
 * 文档页那些路径前端不会请求；这里只处理业务接口的 JSON。
 *
 * @param {any} body
 * @returns {boolean}
 */
function isApiResult(body) {
  return Boolean(
    body
    && typeof body === 'object'
    && Object.prototype.hasOwnProperty.call(body, 'code')
    && Object.prototype.hasOwnProperty.call(body, 'data'),
  )
}

/**
 * 从后端错误体里抽出给人看的说明。
 * 统一返回体优先用 message。
 *
 * @param {number|undefined} status
 * @param {any} body
 * @returns {string}
 */
export function formatBackendError(status, body) {
  if (body && typeof body === 'object') {
    if (typeof body.message === 'string' && body.message.trim() !== '') {
      return body.message
    }
    if (typeof body.error === 'string' && body.error.trim() !== '') {
      const pathText = body.path ? `，路径 ${body.path}` : ''
      return `${status} ${body.error}${pathText}`
    }
  }
  if (typeof body === 'string' && body.trim() !== '') {
    return body
  }
  return status ? `请求失败，HTTP ${status}` : '请求失败'
}

/**
 * 401 时清登录态并回到登录页。
 * 登录请求本身失败时不跳转，页面要留下错误提示。
 *
 * @param {any} config axios 请求配置
 */
function handleUnauthorized(config) {
  const url = config && config.url ? String(config.url) : ''
  if (url.includes('/auth/login') || url.includes('/auth/logout')) {
    return
  }
  // 这里不引用 store / router，避免和登录模块互相导入形成环。
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem('minishop-username')
  if (window.location.pathname !== '/login') {
    window.location.assign('/login')
  }
}

// 创建实例。timeout 避免后端没启动时代理一直挂起。
const http = axios.create({
  baseURL: '/api',
  timeout: 10000,
  headers: {
    Accept: 'application/json',
  },
})

// 请求拦截器：本地有 token 就带上。登录接口也可以带，后端不依赖这次请求的旧 token。
http.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// 响应拦截器：
// 1. HTTP 成功时再看业务 code。code=200 才算成功，并把 data 交给调用方。
// 2. HTTP 4xx / 5xx 时，后端也会返回同一套 { code, message, data }，这里抛出 message。
http.interceptors.response.use(
  (response) => {
    const body = response.data
    if (isApiResult(body)) {
      if (Number(body.code) === SUCCESS_CODE) {
        // 页面继续使用 data。
        // 分类列表仍是数组；商品列表是 { records, total, page, size, fromCache }；详情和新增结果是对象，并带 categoryName。
        return body.data
      }
      // HTTP 是 200，但业务码不是 200 时，仍按失败处理。
      const wrapped = new Error(formatBackendError(body.code, body))
      wrapped.status = body.code
      wrapped.body = body
      if (Number(body.code) === 401) {
        handleUnauthorized(response.config)
      }
      return Promise.reject(wrapped)
    }
    // 万一碰到非统一结构，仍把原始 body 交出去，避免误伤。
    return body
  },
  (error) => {
    // 没有 response：后端没开、代理失败、超时。这和页面本身 ERR_CONNECTION_REFUSED 不是同一件事。
    if (!error.response) {
      const wrapped = new Error('连不上后端。请确认 IDEA 里的 MiniShopApplication 已启动，并且本页是用 npm run dev 打开的。')
      wrapped.status = 0
      wrapped.body = { message: error.message || 'network error' }
      return Promise.reject(wrapped)
    }

    const httpStatus = error.response.status
    const body = error.response.data
    // 业务失败时优先用返回体里的 code，和页面上的「HTTP xxx」提示对齐。
    const status = isApiResult(body) && body.code != null ? body.code : httpStatus
    const wrapped = new Error(formatBackendError(status, body))
    wrapped.status = status
    wrapped.body = body
    if (Number(status) === 401) {
      handleUnauthorized(error.config)
    }
    return Promise.reject(wrapped)
  },
)

export default http
