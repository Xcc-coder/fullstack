/**
 * axios 实例。分类和商品请求都从这里发出。
 *
 * baseURL 用相对路径 /api：
 * - 开发时浏览器请求当前 Vite 源，例如 http://localhost:5173/api/categories/list
 * - Vite 再把 /api 代理到 IDEA 里的 http://localhost:8080
 * - 页面代码里不要写死 127.0.0.1 或 8080
 *
 * 后端业务接口现在统一返回：
 * { code, message, data }
 * 成功 code=200。失败用 400、404 等。
 * 拦截器按 code 判断成败：成功把 data 交给页面，失败抛出 message。
 * 这样分类页、商品页仍然按原来的对象和数组写，不必每个仓库再拆一层。
 */
import axios from 'axios'

/** 和后端约定：成功业务码固定 200。 */
const SUCCESS_CODE = 200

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

// 创建实例。timeout 避免后端没启动时代理一直挂起。
const http = axios.create({
  baseURL: '/api',
  timeout: 10000,
  headers: {
    Accept: 'application/json',
  },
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
        // 分类列表仍是数组；商品列表是 { records, total, page, size }；详情和新增结果是对象。
        return body.data
      }
      // HTTP 是 200，但业务码不是 200 时，仍按失败处理。
      const wrapped = new Error(formatBackendError(body.code, body))
      wrapped.status = body.code
      wrapped.body = body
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
    return Promise.reject(wrapped)
  },
)

export default http
