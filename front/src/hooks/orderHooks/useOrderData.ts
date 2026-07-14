import { ref, computed } from 'vue'
import { getOrderList, getOrderStatusStatistics } from "@/api/orderApi.ts";
import type { Order, OrderStatusData } from "@/types/orderType.ts";

export const OrderStatus = {
    PENDING: 1,
    COOKING: 2,
    PICKUP: 3,
    DELIVERING: 4,
    COMPLETED: 5,
    CANCELLED: 6
}

const orders = ref<Order[]>([])
const total = ref(0)

export async function getOrderListFunction(params: {
    page: number
    pageSize: number
    keyword?: string
    status?: number
    date?: string
    within24h?: boolean
}) {
    try {
        const res = await getOrderList(params)
        const { data: { data } } = res
        orders.value = Array.isArray(data.list) ? data.list : []
        total.value = data.total || 0
    } catch (error) {
        console.error('获取订单失败:', error)
        orders.value = []
        total.value = 0
    }
}

const orderStatus = ref<OrderStatusData>({
    total: 0,
    pending: 0,
    cooking: 0,
    pickup: 0,
    delivering: 0,
    completed: 0,
    cancelled: 0
})

const getOrderStatus = async () => {
    const { data: { data } } = await getOrderStatusStatistics(true)
    orderStatus.value = data;
}

export function useOrderData() {
    getOrderStatus().catch(error => {
        console.error('获取订单数量失败:', error)
    })
    
    const statistics = computed(() => {
        const total = orderStatus.value?.total ?? 0
        const pending = orderStatus.value?.pending ?? 0
        const cooking = orderStatus.value?.cooking ?? 0
        const pickup = orderStatus.value?.pickup ?? 0
        const delivering = orderStatus.value?.delivering ?? 0
        const completed = orderStatus.value?.completed ?? 0
        return { total, pending, cooking, pickup, delivering, completed }
    })

    return {
        orders,
        statistics,
        total,
        getOrderStatus
    }
}