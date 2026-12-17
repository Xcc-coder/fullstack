/**
 * 登录接口。baseURL 已经是 /api。
 *
 * POST /api/auth/login  body: { username, password }
 * GET  /api/auth/me     需要 token
 *
 * 拦截器成功时返回 data：
 * 登录成功是 { token, username }
 * 当前用户是 { username }
 */
import http from './http.js'

/**
 * 登录。失败时拦截器会抛出后端 message。
 *
 * @param {string} username 登录名
 * @param {string} password 明文密码，只在这一次请求里提交
 */
export function login(username, password) {
  return http.post('/auth/login', { username, password })
}

/**
 * 读取当前登录用户。刷新页面后用它恢复顶栏用户名。
 */
export function fetchMe() {
  return http.get('/auth/me')
}
