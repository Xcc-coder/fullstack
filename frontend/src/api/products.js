/**
 * 商品接口。baseURL 已经是 /api。
 * 当前封装列表、详情、新增、修改、删除。
 * 后端返回 { code, message, data }。拦截器在 code=200 时把 data 交给调用方。
 * 所以 get / create / update 拿到的仍是商品对象。
 * 商品列表的 data 是 { records, total, page, size, fromCache }，页面读 data.records。
 * records、详情、新增、修改返回的商品都带 categoryName。
 * fromCache 为 true 表示这次来自 Redis，false 表示刚查过数据库。
 *
 * GET  /api/products/list?page=1&size=10
 * GET  /api/products/list?categoryId=&keyword=&page=&size=
 * GET  /api/products/get?id=
 * POST /api/products/create
 * POST /api/products/update
 * POST /api/products/delete  body: { id }
 * body: { categoryId, name, price, stock, status }
 * update 还要带 id
 */
import http from './http.js'

/**
 * 分页查询未删除商品列表。
 * categoryId 为空时不带这个参数。
 * keyword 为空或只有空格时不带这个参数，后端当成没搜索。
 * page 从 1 开始；size 默认 10。
 * 拦截器取出 data 后，返回值是 { records, total, page, size, fromCache }。
 * records 里每一项都带 categoryName。
 *
 * @param {string|number|null|undefined} categoryId 可选分类筛选
 * @param {string|null|undefined} keyword 可选商品名关键字
 * @param {number} page 页码，从 1 开始
 * @param {number} size 每页条数
 */
export function listProducts(categoryId, keyword, page, size) {
  const params = {
    page,
    size,
  }
  if (categoryId !== '' && categoryId != null) {
    params.categoryId = categoryId
  }
  // 空白关键字不要传给后端，避免缓存 key 和「没搜索」分成两份。
  const trimmedKeyword = keyword == null ? '' : String(keyword).trim()
  if (trimmedKeyword !== '') {
    params.keyword = trimmedKeyword
  }
  return http.get('/products/list', { params })
}

/**
 * 按 id 查询一条未删除商品。
 * 成功时返回的对象带 categoryName。
 * 不存在或已删除时，后端返回 404，message 含「商品不存在或已删除」。
 *
 * @param {string|number} id 商品 id
 */
export function getProduct(id) {
  return http.get('/products/get', {
    params: { id },
  })
}

/**
 * 新增商品。成功时返回的对象带 categoryName。
 *
 * @param {{categoryId:number, name:string, price:number, stock:number, status:number}} payload
 */
export function createProduct(payload) {
  return http.post('/products/create', payload)
}

/**
 * 修改商品。HTTP 方法是 POST，不是 PUT。成功时返回的对象带 categoryName。
 *
 * @param {{id:number, categoryId:number, name:string, price:number, stock:number, status:number}} payload
 */
export function updateProduct(payload) {
  return http.post('/products/update', payload)
}

/**
 * 删除商品。HTTP 方法是 POST，不是 DELETE。
 * 成功时后端返回 { id, message }，message 例如「商品已删除」。
 *
 * @param {number} id 商品 id
 */
export function deleteProduct(id) {
  return http.post('/products/delete', { id })
}
