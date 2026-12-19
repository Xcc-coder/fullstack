/**
 * 用户管理接口。baseURL 已经是 /api。
 *
 * GET  /api/users/list
 * GET  /api/users/get?id=
 * GET  /api/users/role-options
 * POST /api/users/create  body: { username, password, roleIds }
 * POST /api/users/update  body: { id, username, password, roleIds }
 * POST /api/users/delete  body: { id }
 *
 * 成功时拦截器返回 data。用户对象不含密码。
 */
import http from './http.js'

/**
 * 查询未删除用户列表。
 * 需要权限 user:list。成功时返回用户数组，不含密码。
 */
export function listUsers() {
  return http.get('/users/list')
}

/**
 * 按 id 查询一条用户。
 * 当前管理页主要用列表数据回填表单，这个方法留给以后单独打开详情。
 *
 * @param {number|string} id 用户主键
 */
export function getUser(id) {
  return http.get('/users/get', {
    params: { id },
  })
}

/**
 * 用户表单里可勾选的角色。
 * 只要求 user:list，这样没有角色管理权限时，仍然能给用户分配角色。
 */
export function listUserRoleOptions() {
  return http.get('/users/role-options')
}

/**
 * 新增用户。password 是明文，只在这一次请求里提交。
 *
 * @param {{ username: string, password: string, roleIds: number[] }} payload
 */
export function createUser(payload) {
  return http.post('/users/create', payload)
}

/**
 * 修改用户。
 * password 为空字符串时，后端保持原密码。
 * roleIds 是修改后的完整角色集合，不是「再追加一个角色」。
 *
 * @param {{ id: number, username: string, password: string, roleIds: number[] }} payload
 */
export function updateUser(payload) {
  return http.post('/users/update', payload)
}

/**
 * 软删除用户。HTTP 方法是 POST，不是 DELETE。
 *
 * @param {number} id 用户主键
 */
export function deleteUser(id) {
  return http.post('/users/delete', { id })
}
