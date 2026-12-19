/**
 * 分类接口。baseURL 已经是 /api，所以这里只写 /categories/...
 *
 * 约定：查询用 GET，提交用 POST。前端不再调用 PUT、DELETE。
 * 后端返回 { code, message, data }。拦截器在 code=200 时把 data 交给这里的调用方。
 * 所以 listCategories 拿到的仍是分类数组，get / create / update 拿到的仍是分类对象。
 *
 * GET  /api/categories/list
 * GET  /api/categories/get?id=
 * POST /api/categories/create  body: { name }
 * POST /api/categories/update  body: { id, name }
 * POST /api/categories/delete  body: { id }
 */
import http from './http.js'

/** 查询未删除分类列表。 */
export function listCategories() {
  return http.get('/categories/list')
}

/** 按 id 查询一条未删除分类。 */
export function getCategory(id) {
  return http.get('/categories/get', {
    params: { id },
  })
}

/** 新增分类。 */
export function createCategory(name) {
  return http.post('/categories/create', { name })
}

/** 修改未删除分类的名称。id 放在请求体里。 */
export function updateCategory(id, name) {
  return http.post('/categories/update', { id, name })
}

/**
 * 删除分类。HTTP 方法是 POST，不是 DELETE。成功时后端返回 { id, message }。
 * 分类下还有未删除商品时，后端返回 400，message 为「该分类下还有商品，不能删除」。
 */
export function deleteCategory(id) {
  return http.post('/categories/delete', { id })
}
