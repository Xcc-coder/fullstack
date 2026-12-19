/**
 * 权限点只读接口。
 * GET /api/permissions/list
 * 给角色管理页列出全部可勾选权限。这一步不提供新增权限编码。
 */
import http from './http.js'

/**
 * 查询未删除权限列表。
 * 需要权限 permission:list。返回项含 id、code、name，角色表单用 id 提交勾选结果。
 */
export function listPermissions() {
  return http.get('/permissions/list')
}
