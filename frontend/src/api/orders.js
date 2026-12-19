/**
 * 订单接口。baseURL 已经是 /api。
 * 后端按当前登录用户下单、查单、取消。请求里不要传 userId。
 *
 * POST /api/orders/create
 * GET  /api/orders/get?id=
 * GET  /api/orders/list?page=&size=&status=
 * POST /api/orders/cancel  body: { id }
 *
 * 下单没有请求体。买什么、买几件，以后端 Redis 购物车为准。
 * 拦截器在 code=200 时把 data 交给调用方。
 * create / get / cancel 成功时 data 是订单详情：id、orderNo、status、statusText、totalAmount、totalQuantity、createdAt、items。
 * create 还会带 cartCleared：true 表示购物车已清空。
 * list 成功时 data 是 { records, total, page, size }。records 是摘要，不含明细。
 */
import http from './http.js'

/**
 * 用当前登录用户的购物车提交订单。
 * 成功后库存会减少，购物车通常会被清空。订单状态是待支付。
 */
export function createOrder() {
  return http.post('/orders/create')
}

/**
 * 查看当前登录用户自己的一笔订单。
 * 别人的订单或不存在的 id 会 404。
 *
 * @param {number|string} id 订单 id
 */
export function getOrder(id) {
  return http.get('/orders/get', { params: { id } })
}

/**
 * 分页查询当前登录用户自己的订单。
 *
 * @param {{ page?: number, size?: number, status?: number }} params
 */
export function listOrders(params = {}) {
  return http.get('/orders/list', { params })
}

/**
 * 取消自己的待支付订单。成功后库存会加回去。
 *
 * @param {number|string} id 订单 id
 */
export function cancelOrder(id) {
  return http.post('/orders/cancel', { id })
}
