import { ref, computed, onMounted } from 'vue'
import {
    getDashboardStats,
    getOrderTrend,
    getDishRanking,
    getAlertData,
    getEfficiencyData,
    getBadDishRanking
} from '@/api/dashboardApi'
import type {
    DashboardStats,
    OrderTrend,
    DishRanking,
    BadDishRanking,
    AlertData,
    EfficiencyData
} from '@/types/dashboardType'

export function useDashboardData() {
    const loading = ref(false)
    const activeDateRange = ref('7days')

    // 核心统计
    const statsData = ref<DashboardStats>({
        todayRevenue: 0,
        revenueTrend: 0,
        todayOrders: 0,
        ordersTrend: 0,
        avgOrderValue: 0,
        avgOrderTrend: 0,
        netIncome: 0,
        discountRatio: 0,
        incomeTrend: 0,
        goodReviewRate: 0,
        reviewTrend: 0,
        refundRate: 0,
        refundTrend: 0
    })

    const orderTrend = ref<OrderTrend[]>([])

    // 菜品排行拆分为两组
    const saleRanking = ref<DishRanking[]>([])
    const badRanking = ref<BadDishRanking[]>([])

    // 合并成 rankingData 对象，方便组件使用
    const rankingData = computed(() => ({
        saleList: saleRanking.value,
        badList: badRanking.value
    }))

    // 预警数据
    const alertData = ref<AlertData>({
        pendingOrders: 0,
        pendingRefunds: 0,
        urgentNotes: 0,
        hasAlert: false
    })

    // 效率数据
    const efficiencyData = ref<EfficiencyData>({
        avgCookTime: 0,
        avgDeliveryTime: 0,
        overtimeRate: 0
    })

    // 获取统计卡片数据
    const fetchStats = async () => {
        try {
            const res = await getDashboardStats()
            if (res.data?.data) {
                statsData.value = res.data.data
            }
        } catch (error) {
            console.error('获取统计数据失败', error)
        }
    }

    // 订单趋势
    const fetchOrderTrend = async () => {
        try {
            const days = activeDateRange.value === '7days' ? 7 : 30
            const res = await getOrderTrend(days)
            if (res.data?.data) {
                orderTrend.value = res.data.data
            }
        } catch (error) {
            console.error('获取订单趋势失败', error)
        }
    }

    // 销量排行
    const fetchSaleRanking = async () => {
        try {
            const res = await getDishRanking()
            if (res.data?.data) {
                saleRanking.value = res.data.data
            }
        } catch (error) {
            console.error('获取销量排行失败', error)
        }
    }

    // 差评排行
    const fetchBadRanking = async () => {
        try {
            const res = await getBadDishRanking(10) // 默认取 Top10
            if (res.data?.data) {
                badRanking.value = res.data.data
            }
        } catch (error) {
            console.error('获取差评排行失败', error)
        }
    }

    // 预警数据
    const fetchAlertData = async () => {
        try {
            const res = await getAlertData()
            if (res.data?.data) {
                alertData.value = {
                    ...res.data.data,
                    hasAlert: res.data.data.pendingOrders > 0 || res.data.data.pendingRefunds > 0 || res.data.data.urgentNotes > 0
                }
            }
        } catch (error) {
            console.error('获取预警数据失败', error)
        }
    }

    // 效率数据
    const fetchEfficiency = async () => {
        try {
            const res = await getEfficiencyData()
            if (res.data?.data) {
                efficiencyData.value = res.data.data
            }
        } catch (error) {
            console.error('获取效率数据失败', error)
        }
    }

    // 总数据加载
    const fetchData = async () => {
        loading.value = true
        try {
            await Promise.all([
                fetchStats(),
                fetchOrderTrend(),
                fetchSaleRanking(),
                fetchBadRanking(),
                fetchAlertData(),
                fetchEfficiency()
            ])
        } finally {
            loading.value = false
        }
    }

    const setDateRange = (range: string) => {
        activeDateRange.value = range
        fetchOrderTrend() // 仅趋势图需要按时间重新加载
    }

    onMounted(() => {
        fetchData()
    })

    return {
        statsData,
        orderTrend,
        alertData,
        efficiencyData,
        rankingData,        // 包含 saleList 和 badList
        loading,
        activeDateRange,
        setDateRange,
        fetchData
    }
}