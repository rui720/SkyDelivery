import { ref, reactive, watch } from 'vue'
import { ElMessage } from 'element-plus'
import type { SetmealListItem, PageResult } from '@/types/setmealType.ts'
import { getSetmealPage, type SetmealQueryParams } from '@/api/setmealApi.ts'

export function useSetmealList() {
    const searchForm = reactive({
        name: '',
        categoryId: null as number | null,
        status: null as number | null
    })

    const pagination = reactive({
        current: 1,
        size: 10,
        total: 0
    })

    const setmealList = ref<SetmealListItem[]>([])
    const loading = ref(false)

    const fetchSetmealList = async () => {
        loading.value = true
        try {
            const params: SetmealQueryParams = {
                name: searchForm.name || undefined,
                categoryId: searchForm.categoryId === null ? undefined : searchForm.categoryId,
                status: searchForm.status === null ? undefined : searchForm.status,
                page: pagination.current,
                size: pagination.size
            }

            const res = await getSetmealPage(params)
            const data = res.data.data as PageResult<SetmealListItem>

            setmealList.value = data.records
            pagination.total = data.total
            pagination.current = data.current
        } catch (error) {
            ElMessage.error('获取套餐列表失败')
            console.error(error)
        } finally {
            loading.value = false
        }
    }

    const handleSearch = () => {
        pagination.current = 1
        fetchSetmealList()
    }

    const handleReset = () => {
        searchForm.name = ''
        searchForm.categoryId = null
        searchForm.status = null
        pagination.current = 1
        fetchSetmealList()
    }

    const handlePageChange = (page: number) => {
        pagination.current = page
        fetchSetmealList()
    }

    const handleSizeChange = (size: number) => {
        pagination.size = size
        pagination.current = 1
        fetchSetmealList()
    }

    const refresh = () => {
        if (setmealList.value.length === 1 && pagination.current > 1) {
            pagination.current--
        }
        fetchSetmealList()
    }

    let searchTimer: ReturnType<typeof setTimeout> | null = null

    watch(
        () => searchForm.name,
        () => {
            if (searchTimer) {
                clearTimeout(searchTimer)
            }
            searchTimer = setTimeout(() => {
                pagination.current = 1
                fetchSetmealList()
            }, 300)
        }
    )

    watch(
        () => searchForm.categoryId,
        () => {
            pagination.current = 1
            fetchSetmealList()
        }
    )

    watch(
        () => searchForm.status,
        () => {
            pagination.current = 1
            fetchSetmealList()
        }
    )

    fetchSetmealList()

    return {
        searchForm,
        pagination,
        setmealList,
        loading,
        handleSearch,
        handleReset,
        handlePageChange,
        handleSizeChange,
        refresh
    }
}
