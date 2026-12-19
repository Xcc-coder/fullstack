/**
 * 商品页的 Pinia 仓库。
 * 分类下拉、商品列表、筛选、提交状态和错误信息放这里。
 * axios 拦截器已经按统一返回体取出 data。
 * 商品列表的 data 是 { records, total, page, size, fromCache }，这里把 records 放进 products。
 * 每条商品都带 categoryName。搜索关键字和分类筛选一起交给列表接口。
 * fromCache 记下来给页面显示「缓存」或「数据库」。
 * 失败时拦截器会抛出带 message 的错误，页面直接显示这句说明。
 */
import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { listCategories } from '../api/categories.js'
import { createProduct, deleteProduct, getProduct, listProducts, updateProduct } from '../api/products.js'

export const useProductStore = defineStore('product', () => {
  // 未删除分类，给新增表单和列表筛选共用。
  const categories = ref([])
  const categoriesLoading = ref(false)
  const categoriesError = ref('')

  // 当前页商品。筛选或翻页后重新请求。
  const products = ref([])
  const listLoading = ref(false)
  const listError = ref('')
  // 空字符串表示不按分类筛选。
  const filterCategoryId = ref('')
  // 已经提交给列表接口的搜索关键字。空字符串表示没搜索。
  const filterKeyword = ref('')
  // 页码从 1 开始。每页默认 10 条，和后端默认值一致。
  const page = ref(1)
  const size = ref(10)
  // 符合当前筛选条件的总条数，不是当前页条数。
  const total = ref(0)
  // 本次列表是否来自 Redis。null 表示还没拉过列表。
  const fromCache = ref(null)

  const saving = ref(false)
  const created = ref(null)
  // 正在修改的商品。null 表示右侧表单处于新增模式。
  const editing = ref(null)
  // 当前查看的商品详情。
  const selected = ref(null)
  const detailLoading = ref(false)
  const detailError = ref('')

  const lastError = ref('')
  const lastErrorStatus = ref(null)
  const lastErrorBody = ref('')
  const lastSuccess = ref('')

  const isEmpty = computed(() => !listLoading.value && !listError.value && products.value.length === 0)
  // 总页数。没有数据时仍显示第 1 页，避免出现第 0 页。
  const pageCount = computed(() => {
    if (!total.value || !size.value) {
      return 1
    }
    return Math.max(1, Math.ceil(total.value / size.value))
  })
  const hasPrev = computed(() => page.value > 1)
  const hasNext = computed(() => page.value < pageCount.value)

  function clearFeedback() {
    lastError.value = ''
    lastErrorStatus.value = null
    lastErrorBody.value = ''
    lastSuccess.value = ''
  }

  /** 把 axios 拦截器抛出的错误记下来。400 / 404 会带上后端 message。 */
  function captureError(error) {
    lastSuccess.value = ''
    lastErrorStatus.value = error && error.status != null ? error.status : null
    lastError.value = error && error.message ? error.message : '请求失败'
    lastErrorBody.value = error && error.body != null ? JSON.stringify(error.body, null, 2) : ''
  }

  /** 用分类 id 换分类名。新增表单下拉仍用分类列表；商品展示优先用接口返回的 categoryName。 */
  function categoryName(categoryId) {
    const found = categories.value.find((item) => item.id === categoryId)
    return found ? found.name : `分类 ${categoryId}`
  }

  /**
   * 页面上显示的分类名。
   * 新接口会直接返回 categoryName。旧缓存里可能还没有这个字段，这时再按 categoryId 去分类列表里对照。
   *
   * @param {{categoryId?: number, categoryName?: string}|null|undefined} product 商品对象
   */
  function displayCategoryName(product) {
    if (product && product.categoryName) {
      return product.categoryName
    }
    if (!product) {
      return '—'
    }
    return categoryName(product.categoryId)
  }

  /** 拉取分类列表，供下拉和筛选使用。 */
  async function loadCategories() {
    categoriesLoading.value = true
    categoriesError.value = ''
    try {
      const data = await listCategories()
      categories.value = Array.isArray(data) ? data : []
    } catch (error) {
      categories.value = []
      categoriesError.value = error.message || '分类列表加载失败'
      captureError(error)
    } finally {
      categoriesLoading.value = false
    }
  }

  /**
   * 按 id 拉详情。404 时清空选中项，并把后端 message 显示出来。
   *
   * @param {string|number} id 商品 id
   */
  async function loadDetail(id) {
    detailLoading.value = true
    detailError.value = ''
    try {
      const data = await getProduct(id)
      selected.value = data
      lastSuccess.value = `已加载商品 ${data.id}`
      lastError.value = ''
    } catch (error) {
      selected.value = null
      detailError.value = error.message || '详情加载失败'
      captureError(error)
    } finally {
      detailLoading.value = false
    }
  }

  /**
   * 按当前筛选和页码拉取商品列表。
   * 拦截器已经返回 data，所以这里读 data.records。
   * 当前页没有数据、并且不是第 1 页时，回到上一页再查，直到有数据或回到第 1 页。
   */
  async function loadList() {
    listLoading.value = true
    listError.value = ''
    try {
      while (true) {
        const data = await listProducts(filterCategoryId.value, filterKeyword.value, page.value, size.value)
        const records = data && Array.isArray(data.records) ? data.records : []
        total.value = data && data.total != null ? Number(data.total) : 0
        if (data && data.page != null) {
          page.value = Number(data.page)
        }
        if (data && data.size != null) {
          size.value = Number(data.size)
        }
        products.value = records
        // 后端 fromCache=true 表示这次命中 Redis；false 表示刚查过数据库。
        fromCache.value = data && data.fromCache === true
        // 删除或筛选后，当前页可能已经空了。空了就回到上一页。
        if (records.length === 0 && page.value > 1) {
          page.value -= 1
          continue
        }
        break
      }
    } catch (error) {
      products.value = []
      total.value = 0
      fromCache.value = null
      listError.value = error.message || '商品列表加载失败'
      captureError(error)
    } finally {
      listLoading.value = false
    }
  }

  /** 上一页。已经在第 1 页时不再请求。 */
  async function prevPage() {
    if (!hasPrev.value || listLoading.value) {
      return
    }
    page.value -= 1
    await loadList()
  }

  /** 下一页。已经在最后一页时不再请求。 */
  async function nextPage() {
    if (!hasNext.value || listLoading.value) {
      return
    }
    page.value += 1
    await loadList()
  }

  /** 筛选变化后从第 1 页重新查。 */
  async function reloadFromFirstPage() {
    page.value = 1
    await loadList()
  }

  /**
   * 提交搜索。先把关键字记下来，再从第 1 页查。
   * 页面点「搜索」或按回车时调用。空关键字等于取消搜索。
   *
   * @param {string} keyword 搜索框里的原文
   */
  async function searchByKeyword(keyword) {
    filterKeyword.value = keyword == null ? '' : String(keyword).trim()
    await reloadFromFirstPage()
  }

  /**
   * 提交新增。成功后刷新列表，页面能马上看到新商品。
   *
   * @param {{categoryId:number, name:string, price:number, stock:number, status:number}} payload
   */
  async function create(payload) {
    clearFeedback()
    saving.value = true
    try {
      const product = await createProduct(payload)
      created.value = product
      lastSuccess.value = `已新增商品 ${product.id}：${product.name}`
      await loadList()
      return product
    } catch (error) {
      created.value = null
      captureError(error)
      throw error
    } finally {
      saving.value = false
    }
  }

  /** 进入修改模式。页面会把这条商品的当前值填进表单。 */
  function startEdit(product) {
    editing.value = product
    created.value = null
    clearFeedback()
  }

  /** 取消修改，回到新增表单。 */
  function cancelEdit() {
    editing.value = null
  }

  /**
   * 提交修改。成功后刷新列表，并退出修改模式。
   *
   * @param {{id:number, categoryId:number, name:string, price:number, stock:number, status:number}} payload
   */
  async function update(payload) {
    clearFeedback()
    saving.value = true
    try {
      const product = await updateProduct(payload)
      lastSuccess.value = `已修改商品 ${product.id}：${product.name}`
      editing.value = null
      // 如果详情区正在看这条，改完后把最新值带回去。
      if (selected.value && selected.value.id === product.id) {
        selected.value = product
      }
      await loadList()
      return product
    } catch (error) {
      captureError(error)
      throw error
    } finally {
      saving.value = false
    }
  }

  /**
   * 删除商品。成功后刷新列表。
   * 如果正在修改的就是这一条，退出修改模式。
   *
   * @param {number} id 商品 id
   */
  async function remove(id) {
    clearFeedback()
    saving.value = true
    try {
      const result = await deleteProduct(id)
      lastSuccess.value = result && result.message ? result.message : `商品 ${id} 已删除`
      if (editing.value && editing.value.id === id) {
        editing.value = null
      }
      if (created.value && created.value.id === id) {
        created.value = null
      }
      if (selected.value && selected.value.id === id) {
        selected.value = null
      }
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
    categories,
    categoriesLoading,
    categoriesError,
    products,
    listLoading,
    listError,
    filterCategoryId,
    filterKeyword,
    page,
    size,
    total,
    fromCache,
    pageCount,
    hasPrev,
    hasNext,
    saving,
    created,
    editing,
    selected,
    detailLoading,
    detailError,
    lastError,
    lastErrorStatus,
    lastErrorBody,
    lastSuccess,
    isEmpty,
    categoryName,
    displayCategoryName,
    loadCategories,
    loadList,
    prevPage,
    nextPage,
    reloadFromFirstPage,
    searchByKeyword,
    loadDetail,
    create,
    startEdit,
    cancelEdit,
    update,
    remove,
  }
})
