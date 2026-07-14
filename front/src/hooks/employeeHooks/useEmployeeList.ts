// composables/employee/useEmployeeList.ts
import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import type { EmployeeListItem, PageResult } from '@/types/employeeType.ts'
import { getEmployeePage, type EmployeeQueryParams } from '@/api/employeeApi.ts'

export function useEmployeeList() {
    // ========== 搜索状态 ==========
    const searchForm = reactive({
        keyword: '',
        status: null as number | null
    })

    // ========== 分页状态 ==========
    const pagination = reactive({
        current: 1,
        size: 10,
        total: 0
    })

    // ========== 列表数据 ==========
    const employeeList = ref<EmployeeListItem[]>([])
    const loading = ref(false)

    // ========== 方法 ==========

    /**
     * 获取员工列表
     */
    const fetchEmployeeList = async () => {
        loading.value = true
        try {
            const params: EmployeeQueryParams = {
                keyword: searchForm.keyword || undefined,
                status: searchForm.status === null ? undefined : searchForm.status,
                pageNum: pagination.current,
                pageSize: pagination.size
            }

            const res = await getEmployeePage(params)
            const data = res.data.data as PageResult<EmployeeListItem>

            employeeList.value = data.records
            pagination.total = data.total
            pagination.current = data.current
        } catch (error) {
            ElMessage.error('获取员工列表失败')
            console.error(error)
        } finally {
            loading.value = false
        }
    }

    /**
     * 搜索
     */
    const handleSearch = () => {
        pagination.current = 1
        fetchEmployeeList()
    }

    /**
     * 重置搜索
     */
    const handleReset = () => {
        searchForm.keyword = ''
        searchForm.status = null
        pagination.current = 1
        fetchEmployeeList()
    }

    /**
     * 分页变化
     */
    const handlePageChange = (page: number) => {
        pagination.current = page
        fetchEmployeeList()
    }

    const handleSizeChange = (size: number) => {
        pagination.size = size
        pagination.current = 1
        fetchEmployeeList()
    }

    /**
     * 刷新列表
     */
    const refresh = () => {
        if (employeeList.value.length === 1 && pagination.current > 1) {
            pagination.current--
        }
        fetchEmployeeList()
    }

    // 初始化
    fetchEmployeeList()

    return {
        searchForm,
        pagination,
        employeeList,
        loading,
        handleSearch,
        handleReset,
        handlePageChange,
        handleSizeChange,
        refresh
    }
}