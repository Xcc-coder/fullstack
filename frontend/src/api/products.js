/**
 * 商品接口。baseURL 已经是 /api。
 * 这一步只封装已存在的新增接口，不做列表、修改、删除。
 *
 * POST /api/products/create
 * body: { categoryId, name, price, stock, status }
 */
import http from './http.js'

/**
 * 新增商品。
 * 查询分类列表仍走 categories.js 里的 GET /api/categories/list。
 *
 * @param {{categoryId:number, name:string, price:number, stock:number, status:number}} payload
 */
export function createProduct(payload) {
  return http.post('/products/create', payload)
}
