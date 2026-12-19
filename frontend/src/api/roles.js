/**
 * 角色管理接口。baseURL 已经是 /api。
 *
 * GET  /api/roles/list
 * GET  /api/roles/get?id=
 * POST /api/roles/create  body: { code, name, permissionIds }
 * POST /api/roles/update  body: { id, name, permissionIds }
 * POST /api/roles/delete  body: { id }
 */
import http from './http.js'

/**
 * 查询未删除角色列表，含当前权限。
 * 需要权限 role:list。
 */
export function listRoles() {
  return http.get('/roles/list')
}

/**
 * 按 id 查询一条角色。
 * 当前管理页主要用列表数据回填表单，这个方法留给以后单独打开详情。
 *
 * @param {number|string} id 角色主键
 */
export function getRole(id) {
  return http.get('/roles/get', {
    params: { id },
  })
}

/**
 * 新增角色。code 创建后不能再改。
 *
 * @param {{ code: string, name: string, permissionIds: number[] }} payload
 */
export function createRole(payload) {
  return http.post('/roles/create', payload)
}

/**
 * 修改角色名和权限。
 * permissionIds 是修改后的完整权限集合。请求体里不要再传 code。
 *
 * @param {{ id: number, name: string, permissionIds: number[] }} payload
 */
export function updateRole(payload) {
  return http.post('/roles/update', payload)
}

/**
 * 软删除角色。内置 ADMIN、VIEWER 会被后端拒绝。
 *
 * @param {number} id 角色主键
 */
export function deleteRole(id) {
  return http.post('/roles/delete', { id })
}
