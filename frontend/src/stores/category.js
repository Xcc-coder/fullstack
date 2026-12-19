/**
 * 分类调试页的 Pinia 仓库。
 * 列表、当前选中项、加载和错误状态放这里，页面组件只负责展示和点击。
 * axios 拦截器已经按统一返回体取出 data，这里拿到的仍是分类数组或分类对象。
 * 失败时拦截器会抛出带 message 的错误，页面直接显示这句说明。
 */
import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import {
  createCategory,
  deleteCategory,
  getCategory,
  listCategories,
  updateCategory,
} from '../api/categories.js'

export const useCategoryStore = defineStore('category', () => {
  // 未删除分类列表。
  const categories = ref([])
  // 当前查看的分类详情。
  const selected = ref(null)

  const listLoading = ref(false)
  const listError = ref('')
  const detailLoading = ref(false)
  const detailError = ref('')
  const saving = ref(false)

  // 顶部反馈：成功一句，失败时带上 HTTP 状态和后端原文。
  const lastSuccess = ref('')
  const lastError = ref('')
  const lastErrorStatus = ref(null)
  const lastErrorBody = ref('')

  const isEmpty = computed(() => !listLoading.value && !listError.value && categories.value.length === 0)

  function clearFeedback() {
    lastSuccess.value = ''
    lastError.value = ''
    lastErrorStatus.value = null
    lastErrorBody.value = ''
  }

  /** 把拦截器抛出的错误记到页面顶部。400 / 404 的 message 会显示出来。 */
  function captureError(error) {
    lastSuccess.value = ''
    lastErrorStatus.value = error && error.status != null ? error.status : null
    lastError.value = error && error.message ? error.message : '请求失败'
    lastErrorBody.value = error && error.body != null ? JSON.stringify(error.body, null, 2) : ''
  }

  /** 拉取列表。页面进入时、增删改成功后都会调用。 */
  async function loadList() {
    listLoading.value = true
    listError.value = ''
    try {
      const data = await listCategories()
      categories.value = Array.isArray(data) ? data : []
    } catch (error) {
      categories.value = []
      listError.value = error.message || '列表加载失败'
      captureError(error)
    } finally {
      listLoading.value = false
    }
  }

  /** 按 id 拉详情。404 时清空选中项，并把后端 message 显示出来。 */
  async function loadDetail(id) {
    detailLoading.value = true
    detailError.value = ''
    try {
      const data = await getCategory(id)
      selected.value = data
      lastSuccess.value = `已加载分类 ${data.id}`
      lastError.value = ''
    } catch (error) {
      selected.value = null
      detailError.value = error.message || '详情加载失败'
      captureError(error)
    } finally {
      detailLoading.value = false
    }
  }

  /** 新增后刷新列表，并选中新建的那一条。 */
  async function create(name) {
    clearFeedback()
    saving.value = true
    try {
      const created = await createCategory(name)
      lastSuccess.value = `已新增分类 ${created.id}：${created.name}`
      await loadList()
      await loadDetail(created.id)
      return created
    } catch (error) {
      captureError(error)
      throw error
    } finally {
      saving.value = false
    }
  }

  /** 保存当前选中分类的新名称。 */
  async function updateSelected(name) {
    if (!selected.value) {
      return
    }
    clearFeedback()
    saving.value = true
    try {
      const updated = await updateCategory(selected.value.id, name)
      lastSuccess.value = `已修改分类 ${updated.id}`
      selected.value = updated
      await loadList()
      return updated
    } catch (error) {
      captureError(error)
      throw error
    } finally {
      saving.value = false
    }
  }

  /**
   * 删除分类。成功后如果删的是当前详情，就清空选中项。
   * 分类下还有未删除商品时，后端返回 400，message 为「该分类下还有商品，不能删除」。
   */
  async function remove(id) {
    clearFeedback()
    saving.value = true
    try {
      const result = await deleteCategory(id)
      lastSuccess.value = result && result.message ? result.message : `分类 ${id} 已删除`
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
    selected,
    listLoading,
    listError,
    detailLoading,
    detailError,
    saving,
    lastSuccess,
    lastError,
    lastErrorStatus,
    lastErrorBody,
    isEmpty,
    loadList,
    loadDetail,
    create,
    updateSelected,
    remove,
  }
})
