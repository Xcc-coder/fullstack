/**
 * 购物车接口。baseURL 已经是 /api。
 * 后端按当前登录用户读写 Redis Hash，请求体不要传 userId。
 *
 * GET  /api/cart/list
 * POST /api/cart/add     body: { productId, quantity }
 * POST /api/cart/update  body: { productId, quantity }  quantity 是改完后的数量
 * POST /api/cart/delete  body: { productId }
 *
 * 拦截器在 code=200 时把 data 交给调用方。
 * list / add / update 成功时 data 是 { items, totalQuantity, totalAmount }。
 * delete 成功时 data 是 { productId, message }。
 */
import http from './http.js'

/**
 * 查询当前登录用户的购物车。
 * 没有商品时 items 为空数组。
 */
export function listCart() {
  return http.get('/cart/list')
}

/**
 * 加入购物车。购物车里已有该商品时，后端会把数量累加。
 *
 * @param {number} productId 商品 id
 * @param {number} quantity 本次增加的数量，至少为 1
 */
export function addCartItem(productId, quantity) {
  return http.post('/cart/add', { productId, quantity })
}

/**
 * 修改购物车数量。quantity 是修改后的数量，不是再增加多少。
 *
 * @param {number} productId 商品 id
 * @param {number} quantity 修改后的数量，至少为 1
 */
export function updateCartItem(productId, quantity) {
  return http.post('/cart/update', { productId, quantity })
}

/**
 * 从购物车删除一件商品。HTTP 方法是 POST，不是 DELETE。
 *
 * @param {number} productId 商品 id
 */
export function deleteCartItem(productId) {
  return http.post('/cart/delete', { productId })
}
