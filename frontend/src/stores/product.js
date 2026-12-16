/**
 * 商品新增页的 Pinia 仓库。
 * 分类下拉、提交状态、成功结果和错误信息放这里，页面只负责表单展示。
 */
import { defineStore } from 'pinia'
import { ref } from 'vue'
import { listCategories } from '../api/categories.js'
import { createProduct } from '../api/products.js'

export const useProductStore = defineStore('product', () => {
  // 未删除分类，给下拉框用。
  const categories = ref([])
  const categoriesLoading = ref(false)
  const categoriesError = ref('')

  const saving = ref(false)
  // 最近一次新增成功后，后端返回的完整商品。
  const created = ref(null)

  const lastError = ref('')
  const lastErrorStatus = ref(null)
  const lastErrorBody = ref('')
  const lastSuccess = ref('')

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

  /** 拉取分类列表，供下拉选择。 */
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
   * 提交新增。成功后保存后端返回的商品，页面至少能看到 id 和名称。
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
      return product
    } catch (error) {
      created.value = null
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
    saving,
    created,
    lastError,
    lastErrorStatus,
    lastErrorBody,
    lastSuccess,
    loadCategories,
    create,
  }
})
