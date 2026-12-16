/**
 * 商品页的 Pinia 仓库。
 * 分类下拉、商品列表、筛选、提交状态和错误信息放这里。
 * axios 拦截器已经按统一返回体取出 data，这里拿到的仍是商品数组或商品对象。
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

  // 当前列表。筛选变化后重新请求。
  const products = ref([])
  const listLoading = ref(false)
  const listError = ref('')
  // 空字符串表示不按分类筛选。
  const filterCategoryId = ref('')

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

  /** 用分类 id 换分类名。列表接口只返回 categoryId，页面要显示名称。 */
  function categoryName(categoryId) {
    const found = categories.value.find((item) => item.id === categoryId)
    return found ? found.name : `分类 ${categoryId}`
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

  /** 按当前筛选条件拉取商品列表。 */
  async function loadList() {
    listLoading.value = true
    listError.value = ''
    try {
      const data = await listProducts(filterCategoryId.value)
      products.value = Array.isArray(data) ? data : []
    } catch (error) {
      products.value = []
      listError.value = error.message || '商品列表加载失败'
      captureError(error)
    } finally {
      listLoading.value = false
    }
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
    loadCategories,
    loadList,
    loadDetail,
    create,
    startEdit,
    cancelEdit,
    update,
    remove,
  }
})
