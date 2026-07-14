import { ref, computed, watch } from 'vue'
import { useOrderData, OrderStatus, getOrderListFunction } from './useOrderData'

export function useOrderFilter() {
    const { orders, statistics, total: orderTotal } = useOrderData()

    const searchKeyword = ref('')
    const searchDate = ref('')
    const activeTab = ref('all')
    const page = ref(1)
    const pageSize = ref(10)

    const filteredOrders = computed(() => {
        return orders.value
    })

    const total = computed(() => orderTotal.value)
    const totalPages = computed(() => Math.ceil(total.value / pageSize.value))

    const displayPages = computed(() => {
        const pages = []
        const start = Math.max(1, page.value - 2)
        const end = Math.min(totalPages.value, page.value + 2)
        for (let i = start; i <= end; i++) {
            pages.push(i)
        }
        return pages
    })

    const getStatusFromTab = (tab: string): number | undefined => {
        const statusMap: Record<string, number> = {
            pending: OrderStatus.PENDING,
            cooking: OrderStatus.COOKING,
            pickup: OrderStatus.PICKUP,
            delivering: OrderStatus.DELIVERING,
            completed: OrderStatus.COMPLETED
        }
        return statusMap[tab]
    }

    const fetchOrders = () => {
        const params: any = {
            page: page.value,
            pageSize: pageSize.value,
            within24h: true
        }
        
        if (searchKeyword.value) {
            params.keyword = searchKeyword.value
        }
        
        const status = getStatusFromTab(activeTab.value)
        if (status) {
            params.status = status
        }
        
        if (searchDate.value) {
            params.date = searchDate.value
        }

        getOrderListFunction(params).catch(error => {
            console.error('获取订单列表失败:', error)
        })
    }

    watch([searchKeyword, searchDate], () => {
        page.value = 1
        fetchOrders()
    })

    watch(activeTab, () => {
        page.value = 1
        fetchOrders()
    })

    const switchTab = (tab: string) => {
        activeTab.value = tab
    }

    const searchOrders = () => {
        page.value = 1
        fetchOrders()
    }

    const resetSearch = () => {
        searchKeyword.value = ''
        searchDate.value = ''
        activeTab.value = 'all'
        page.value = 1
        fetchOrders()
    }

    const prevPage = () => {
        if (page.value > 1) page.value--
    }

    const nextPage = () => {
        if (page.value < totalPages.value) page.value++
    }

    const handleSizeChange = (val: number) => {
        pageSize.value = val
        page.value = 1
        fetchOrders()
    }

    const handleCurrentChange = (val: number) => {
        page.value = val
        fetchOrders()
    }

    return {
        searchKeyword,
        searchDate,
        activeTab,
        page,
        pageSize,
        filteredOrders,
        total,
        displayPages,
        totalPages,
        switchTab,
        searchOrders,
        resetSearch,
        prevPage,
        nextPage,
        handleSizeChange,
        handleCurrentChange,
        fetchOrders
    }
}