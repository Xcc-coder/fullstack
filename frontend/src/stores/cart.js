/**
 * 购物车 Pinia 仓库。
 * 列表、件数、金额、加载和错误都放这里。
 * 顶栏件数、商品页加购、购物车页改数量、删除和下单，都走同一份状态，避免几个地方各记一份。
 *
 * 后端 add / update 成功后会直接返回最新列表，这里用返回值覆盖本地，不必再请求一次 list。
 * delete 成功后接口只返回被删的 productId，所以删完要重新拉列表。
 */
import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { addCartItem, deleteCartItem, listCart, updateCartItem } from '../api/cart.js'
import { createOrder } from '../api/orders.js'

export const useCartStore = defineStore('cart', () => {
  // 当前用户购物车明细。没有商品时是空数组。
  const items = ref([])
  const totalQuantity = ref(0)
  const totalAmount = ref(0)
  const listLoading = ref(false)
  const listError = ref('')
  const saving = ref(false)
  const lastError = ref('')
  const lastErrorStatus = ref(null)
  const lastSuccess = ref('')

  const isEmpty = computed(() => !listLoading.value && !listError.value && items.value.length === 0)
  // 有不可购买的行时，页面提示先删掉或改数量。这种状态下不允许提交订单。
  const hasUnavailable = computed(() => items.value.some((item) => item && item.available === false))

  function clearFeedback() {
    lastError.value = ''
    lastErrorStatus.value = null
    lastSuccess.value = ''
  }

  /** 把 axios 拦截器抛出的错误记下来。400 / 404 / 500 会带上后端 message。 */
  function captureError(error) {
    lastSuccess.value = ''
    lastErrorStatus.value = error && error.status != null ? error.status : null
    lastError.value = error && error.message ? error.message : '请求失败'
  }

  /**
   * 用接口返回的购物车对象覆盖本地状态。
   * 缺字段时写成空值，避免页面读到 undefined。
   *
   * @param {any} data
   */
  function applyCart(data) {
    items.value = data && Array.isArray(data.items) ? data.items : []
    totalQuantity.value = data && data.totalQuantity != null ? Number(data.totalQuantity) : 0
    totalAmount.value = data && data.totalAmount != null ? data.totalAmount : 0
  }

  /** 退出登录时清掉购物车内存，避免下一个账号短暂看到上一个账号的件数。 */
  function reset() {
    items.value = []
    totalQuantity.value = 0
    totalAmount.value = 0
    listLoading.value = false
    listError.value = ''
    saving.value = false
    clearFeedback()
  }

  /** 拉取当前用户购物车。顶栏件数和购物车页都走这里。 */
  async function loadList() {
    listLoading.value = true
    listError.value = ''
    try {
      const data = await listCart()
      applyCart(data)
    } catch (error) {
      items.value = []
      totalQuantity.value = 0
      totalAmount.value = 0
      listError.value = error.message || '购物车加载失败'
      captureError(error)
    } finally {
      listLoading.value = false
    }
  }

  /**
   * 加入购物车。成功后本地就是最新列表。
   *
   * @param {number} productId 商品 id
   * @param {number} quantity 本次增加的数量
   */
  async function add(productId, quantity) {
    clearFeedback()
    saving.value = true
    try {
      const data = await addCartItem(productId, quantity)
      applyCart(data)
      lastSuccess.value = '已加入购物车'
      return data
    } catch (error) {
      captureError(error)
      throw error
    } finally {
      saving.value = false
    }
  }

  /**
   * 把某件商品改成指定数量。
   *
   * @param {number} productId 商品 id
   * @param {number} quantity 修改后的数量
   */
  async function updateQuantity(productId, quantity) {
    clearFeedback()
    saving.value = true
    try {
      const data = await updateCartItem(productId, quantity)
      applyCart(data)
      lastSuccess.value = '购物车数量已更新'
      return data
    } catch (error) {
      captureError(error)
      throw error
    } finally {
      saving.value = false
    }
  }

  /**
   * 用当前购物车提交订单。
   * 成功后后端会按条件更新扣库存，并尽量清空 Redis 购物车。这里再拉一次列表，顶栏件数才会变成 0。
   * 库存不够时后端返回 400，购物车保持原样。
   * 如果订单已生成但购物车没清掉，仍返回订单，同时留下提示。
   *
   * @returns {Promise<any>} 新订单详情
   */
  async function checkout() {
    clearFeedback()
    saving.value = true
    try {
      const order = await createOrder()
      await loadList()
      if (order && order.cartCleared === false) {
        lastSuccess.value = '订单已提交，但购物车没有清空。请刷新购物车核对。'
      } else {
        lastSuccess.value = '订单已提交'
      }
      return order
    } catch (error) {
      captureError(error)
      throw error
    } finally {
      saving.value = false
    }
  }

  /**
   * 从购物车删除一件商品。成功后重新拉列表，件数和金额才会一起更新。
   *
   * @param {number} productId 商品 id
   */
  async function remove(productId) {
    clearFeedback()
    saving.value = true
    try {
      const result = await deleteCartItem(productId)
      lastSuccess.value = result && result.message ? result.message : '已从购物车删除'
      await loadList()
      return result
    } catch (error) {
      captureError(error)
      throw error
    } finally {
      saving.value = false
    }
  }

  return {
    items,
    totalQuantity,
    totalAmount,
    listLoading,
    listError,
    saving,
    lastError,
    lastErrorStatus,
    lastSuccess,
    isEmpty,
    hasUnavailable,
    loadList,
    add,
    updateQuantity,
    remove,
    checkout,
    reset,
    clearFeedback,
  }
})
