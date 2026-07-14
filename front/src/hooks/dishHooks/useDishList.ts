import { ref, reactive, watch } from 'vue'
import { ElMessage } from 'element-plus'
import type { DishListItem, PageResult } from '@/types/dishType.ts'
import { getDishPage, type DishQueryParams } from '@/api/dishApi.ts'

export function useDishList() {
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

    const dishList = ref<DishListItem[]>([])
    const loading = ref(false)

    const fetchDishList = async () => {
        loading.value = true
        try {
            const params: DishQueryParams = {
                name: searchForm.name || undefined,
                categoryId: searchForm.categoryId === null ? undefined : searchForm.categoryId,
                status: searchForm.status === null ? undefined : searchForm.status,
                page: pagination.current,
                size: pagination.size
            }

            const res = await getDishPage(params)
            const data = res.data.data as PageResult<DishListItem>

            dishList.value = data.records
            pagination.total = data.total
            pagination.current = data.current
        } catch (error) {
            ElMessage.error('获取菜品列表失败')
            console.error(error)
        } finally {
            loading.value = false
        }
    }

    const handleSearch = () => {
        pagination.current = 1
        fetchDishList()
    }

    const handleReset = () => {
        searchForm.name = ''
        searchForm.categoryId = null
        searchForm.status = null
        pagination.current = 1
        fetchDishList()
    }

    const handlePageChange = (page: number) => {
        pagination.current = page
        fetchDishList()
    }

    const handleSizeChange = (size: number) => {
        pagination.size = size
        pagination.current = 1
        fetchDishList()
    }

    const refresh = () => {
        if (dishList.value.length === 1 && pagination.current > 1) {
            pagination.current--
        }
        fetchDishList()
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
                fetchDishList()
            }, 300)
        }
    )

    watch(
        () => searchForm.categoryId,
        () => {
            pagination.current = 1
            fetchDishList()
        }
    )

    watch(
        () => searchForm.status,
        () => {
            pagination.current = 1
            fetchDishList()
        }
    )

    fetchDishList()

    return {
        searchForm,
        pagination,
        dishList,
        loading,
        handleSearch,
        handleReset,
        handlePageChange,
        handleSizeChange,
        refresh
    }
}
