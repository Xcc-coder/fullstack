/**
 * axios 实例。分类和商品请求都从这里发出。
 *
 * baseURL 用相对路径 /api：
 * - 开发时浏览器请求当前 Vite 源，例如 http://localhost:5173/api/categories/list
 * - Vite 再把 /api 代理到 IDEA 里的 http://localhost:8080
 * - 页面代码里不要写死 127.0.0.1 或 8080
 */
import axios from 'axios'

/**
 * 从后端错误体里抽出给人看的说明。
 * 400 / 404 都会带 message。如果没有 message，再退回 Spring 默认的 error / path。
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
    // Spring 默认 400 体有时把字段错误放在 errors 数组里。
    if (Array.isArray(body.errors) && body.errors.length > 0) {
      const texts = body.errors
        .map((item) => (item && (item.defaultMessage || item.message)) || '')
        .filter((text) => text)
      if (texts.length > 0) {
        return texts.join('；')
      }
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

// 响应拦截器：成功只把 data 交给调用方；失败整理成带 status / body / message 的 Error。
http.interceptors.response.use(
  (response) => response.data,
  (error) => {
    // 没有 response：后端没开、代理失败、超时。这和页面本身 ERR_CONNECTION_REFUSED 不是同一件事。
    if (!error.response) {
      const wrapped = new Error('连不上后端。请确认 IDEA 里的 MiniShopApplication 已启动，并且本页是用 npm run dev 打开的。')
      wrapped.status = 0
      wrapped.body = { message: error.message || 'network error' }
      return Promise.reject(wrapped)
    }

    const status = error.response.status
    const body = error.response.data
    const wrapped = new Error(formatBackendError(status, body))
    wrapped.status = status
    wrapped.body = body
    return Promise.reject(wrapped)
  },
)

export default http
