/**
 * 商品接口。baseURL 已经是 /api。
 * 当前封装列表和新增，不做修改、删除。
 *
 * GET  /api/products/list
 * GET  /api/products/list?categoryId=
 * POST /api/products/create
 * body: { categoryId, name, price, stock, status }
 */
import http from './http.js'

/**
 * 查询未删除商品列表。
 * categoryId 为空时不带这个参数，后端会返回全部未删除商品。
 *
 * @param {string|number|null|undefined} categoryId 可选分类筛选
 */
export function listProducts(categoryId) {
  const params = {}
  if (categoryId !== '' && categoryId != null) {
    params.categoryId = categoryId
  }
  return http.get('/products/list', { params })
}

/**
 * 新增商品。
 *
 * @param {{categoryId:number, name:string, price:number, stock:number, status:number}} payload
 */
export function createProduct(payload) {
  return http.post('/products/create', payload)
}
