import { ref, reactive, watch } from 'vue'
import { ElMessage } from 'element-plus'
import type { CategoryListItem, PageResult } from '@/types/categoryType.ts'
import { getCategoryPage, type CategoryQueryParams } from '@/api/categoryApi.ts'

export function useCategoryList() {
    const searchForm = reactive({
        name: '',
        type: null as number | null,
        status: null as number | null
    })

    const pagination = reactive({
        current: 1,
        size: 10,
        total: 0
    })

    const categoryList = ref<CategoryListItem[]>([])
    const loading = ref(false)

    const fetchCategoryList = async () => {
        loading.value = true
        try {
            const params: CategoryQueryParams = {
                name: searchForm.name || undefined,
                type: searchForm.type === null ? undefined : searchForm.type,
                status: searchForm.status === null ? undefined : searchForm.status,
                page: pagination.current,
                size: pagination.size
            }

            const res = await getCategoryPage(params)
            const data = res.data.data as PageResult<CategoryListItem>

            categoryList.value = data.records
            pagination.total = data.total
            pagination.current = data.current
        } catch (error) {
            ElMessage.error('获取分类列表失败')
            console.error(error)
        } finally {
            loading.value = false
        }
    }

    const handleSearch = () => {
        pagination.current = 1
        fetchCategoryList()
    }

    const handleReset = () => {
        searchForm.name = ''
        searchForm.type = null
        searchForm.status = null
        pagination.current = 1
        fetchCategoryList()
    }

    const handlePageChange = (page: number) => {
        pagination.current = page
        fetchCategoryList()
    }

    const handleSizeChange = (size: number) => {
        pagination.size = size
        pagination.current = 1
        fetchCategoryList()
    }

    const refresh = () => {
        if (categoryList.value.length === 1 && pagination.current > 1) {
            pagination.current--
        }
        fetchCategoryList()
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
                fetchCategoryList()
            }, 300)
        }
    )

    watch(
        () => searchForm.type,
        () => {
            pagination.current = 1
            fetchCategoryList()
        }
    )

    watch(
        () => searchForm.status,
        () => {
            pagination.current = 1
            fetchCategoryList()
        }
    )

    fetchCategoryList()

    return {
        searchForm,
        pagination,
        categoryList,
        loading,
        handleSearch,
        handleReset,
        handlePageChange,
        handleSizeChange,
        refresh
    }
}
