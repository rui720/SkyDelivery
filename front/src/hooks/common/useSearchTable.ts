import { reactive, watch } from 'vue'

/**
 * 通用搜索与分页 Hook
 * 统一管理 searchForm + pagination + watch + 防抖
 * 所有管理页面共用此 hook，修改一处即可全局生效
 */
export interface UseSearchTableConfig {
  /** 初始搜索条件 */
  searchForm: Record<string, any>
  /** 数据加载函数（需手动实现） */
  fetchData: () => Promise<void>
  /** 防抖延迟（默认 300ms） */
  debounce?: number
}

export function useSearchTable(config: UseSearchTableConfig) {
  const { searchForm: initialForm, fetchData, debounce = 300 } = config

  const searchForm = reactive({ ...initialForm })
  const pagination = reactive({
    current: 1,
    size: 10,
    total: 0
  })

  const handleSearch = () => {
    pagination.current = 1
    fetchData()
  }

  const handleReset = () => {
    Object.keys(initialForm).forEach(key => {
      searchForm[key] = initialForm[key]
    })
    // 重置后自动触发 watch，会自动查询
  }

  const handlePageChange = (page: number) => {
    pagination.current = page
    fetchData()
  }

  const handleSizeChange = (size: number) => {
    pagination.size = size
    pagination.current = 1
    fetchData()
  }

  // 防抖 + 自动搜索
  let timer: ReturnType<typeof setTimeout> | null = null
  watch(searchForm, () => {
    if (timer) clearTimeout(timer)
    timer = setTimeout(() => {
      pagination.current = 1
      fetchData()
    }, debounce)
  }, { deep: true })

  return {
    searchForm,
    pagination,
    handleSearch,
    handleReset,
    handlePageChange,
    handleSizeChange
  }
}
