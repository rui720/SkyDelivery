import { ref, reactive, watch } from 'vue'
import { ElMessage } from 'element-plus'
import type { UserListItem, PageResult } from '@/types/userType.ts'
import { getUserPage, type UserQueryParams } from '@/api/userApi.ts'

export function useUserList() {
    const searchForm = reactive({
        name: '',
        phone: '',
        sex: ''
    })

    const pagination = reactive({
        current: 1,
        size: 10,
        total: 0
    })

    const userList = ref<UserListItem[]>([])
    const loading = ref(false)

    const fetchUserList = async () => {
        loading.value = true
        try {
            const params: UserQueryParams = {
                name: searchForm.name || undefined,
                phone: searchForm.phone || undefined,
                sex: searchForm.sex || undefined,
                page: pagination.current,
                size: pagination.size
            }

            const res = await getUserPage(params)
            const data = res.data.data as PageResult<UserListItem>

            userList.value = data.records
            pagination.total = data.total
            pagination.current = data.current
        } catch (error) {
            ElMessage.error('获取用户列表失败')
            console.error(error)
        } finally {
            loading.value = false
        }
    }

    const handleSearch = () => {
        pagination.current = 1
        fetchUserList()
    }

    const handleReset = () => {
        searchForm.name = ''
        searchForm.phone = ''
        searchForm.sex = ''
        pagination.current = 1
        fetchUserList()
    }

    const handlePageChange = (page: number) => {
        pagination.current = page
        fetchUserList()
    }

    const handleSizeChange = (size: number) => {
        pagination.size = size
        pagination.current = 1
        fetchUserList()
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
                fetchUserList()
            }, 300)
        }
    )

    watch(
        () => searchForm.phone,
        () => {
            if (searchTimer) {
                clearTimeout(searchTimer)
            }
            searchTimer = setTimeout(() => {
                pagination.current = 1
                fetchUserList()
            }, 300)
        }
    )

    watch(
        () => searchForm.sex,
        () => {
            pagination.current = 1
            fetchUserList()
        }
    )

    fetchUserList()

    return {
        searchForm,
        pagination,
        userList,
        loading,
        handleSearch,
        handleReset,
        handlePageChange,
        handleSizeChange
    }
}
