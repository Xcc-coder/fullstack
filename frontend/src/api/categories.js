/**
 * 分类接口。baseURL 已经是 /api，所以这里只写 /categories...
 * 最终浏览器看到的路径仍是 /api/categories。
 *
 * GET    /api/categories
 * GET    /api/categories/{id}
 * POST   /api/categories          body: { name }
 * PUT    /api/categories/{id}     body: { name }
 * DELETE /api/categories/{id}
 */
import http from './http.js'

/** 查询未删除分类列表。 */
export function listCategories() {
  return http.get('/categories')
}

/** 按 id 查询一条未删除分类。 */
export function getCategory(id) {
  return http.get(`/categories/${id}`)
}

/** 新增分类。 */
export function createCategory(name) {
  return http.post('/categories', { name })
}

/** 修改未删除分类的名称。 */
export function updateCategory(id, name) {
  return http.put(`/categories/${id}`, { name })
}

/** 软删除分类。成功时后端返回 { id, message }。 */
export function deleteCategory(id) {
  return http.delete(`/categories/${id}`)
}
