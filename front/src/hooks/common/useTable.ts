import { ref, reactive, watch } from 'vue'
import { ElMessage } from 'element-plus'

export interface TableConfig<T> {
  fetchApi: (params: any) => Promise<any>
  watchFields?: string[]
}

export function useTable<T>(config: TableConfig<T>) {
  const list = ref<T[]>([])
  const loading = ref(false)
  const pagination = reactive({
    current: 1,
    size: 10,
    total: 0
  })

  const fetchData = async (params?: any) => {
    loading.value = true
    try {
      const res = await config.fetchApi({
        ...params,
        page: pagination.current,
        size: pagination.size
      })
      
      list.value = res.data.records || res.data
      pagination.total = res.data.total || 0
      pagination.current = res.data.current || 1
    } catch (error) {
      ElMessage.error('获取数据失败')
      console.error(error)
    } finally {
      loading.value = false
    }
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

  const refresh = () => {
    if (list.value.length === 1 && pagination.current > 1) {
      pagination.current--
    }
    fetchData()
  }

  return {
    list,
    loading,
    pagination,
    fetchData,
    handlePageChange,
    handleSizeChange,
    refresh
  }
}
