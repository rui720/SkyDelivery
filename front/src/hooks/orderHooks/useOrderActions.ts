import { ref } from 'vue'
import { ElMessageBox, ElMessage } from 'element-plus'
import { useOrderData, OrderStatus, getOrderListFunction } from './useOrderData'
import { acceptOrder, rejectOrder, completeCooking } from '@/api/orderApi'

export function useOrderActions() {
    const { orders, getOrderStatus } = useOrderData()

    const showRejectModal = ref(false)
    const showDetailDrawer = ref(false)
    const rejectReason = ref('')
    const currentOrder = ref<any>(null)
    
    let refreshCallback: (() => void) | null = null

    const setRefreshCallback = (callback: () => void) => {
        refreshCallback = callback
    }

    const refreshData = async () => {
        if (refreshCallback) {
            refreshCallback()
        }
        await getOrderStatus()
    }

    const getStatusClass = (status: number) => {
        const classes: Record<number, string> = {
            [OrderStatus.PENDING]: 'status-pending',
            [OrderStatus.COOKING]: 'status-cooking',
            [OrderStatus.PICKUP]: 'status-pickup',
            [OrderStatus.DELIVERING]: 'status-delivering',
            [OrderStatus.COMPLETED]: 'status-completed',
            [OrderStatus.CANCELLED]: 'status-cancelled'
        }
        return classes[status] || ''
    }

    const getStatusText = (status: number) => {
        const texts: Record<number, string> = {
            [OrderStatus.PENDING]: '待接单',
            [OrderStatus.COOKING]: '备餐中',
            [OrderStatus.PICKUP]: '待取餐',
            [OrderStatus.DELIVERING]: '派送中',
            [OrderStatus.COMPLETED]: '已完成',
            [OrderStatus.CANCELLED]: '已取消'
        }
        return texts[status] || '未知'
    }

    const handleAccept = async (order: any) => {
        try {
            await ElMessageBox.confirm('确认接单吗？', '提示', {
                confirmButtonText: '确定',
                cancelButtonText: '取消',
                type: 'warning'
            })
            
            await acceptOrder(order.id)
            ElMessage.success('接单成功')
            order.status = OrderStatus.COOKING
            
            await refreshData()
        } catch (error: any) {
            if (error !== 'cancel') {
                ElMessage.error(error.message || '接单失败')
            }
        }
    }

    const openRejectModal = (order: any) => {
        currentOrder.value = order
        showRejectModal.value = true
    }

    const confirmReject = async () => {
        if (!rejectReason.value.trim()) {
            ElMessage.warning('请填写拒单原因')
            return
        }
        
        try {
            await rejectOrder(currentOrder.value.id, rejectReason.value)
            ElMessage.success('拒单成功')
            currentOrder.value.status = OrderStatus.CANCELLED
            currentOrder.value.cancelReason = rejectReason.value
            closeRejectModal()
            
            await refreshData()
        } catch (error: any) {
            ElMessage.error(error.message || '拒单失败')
        }
    }

    const closeRejectModal = () => {
        showRejectModal.value = false
        rejectReason.value = ''
        currentOrder.value = null
    }

    const printReceipt = (order: any) => {
        console.log('打印小票', order.orderNo)
        alert(`正在打印订单 ${order.orderNo} 的小票...`)
    }

    const handleCookComplete = async (order: any) => {
        try {
            await ElMessageBox.confirm('确认备餐完成吗？', '提示', {
                confirmButtonText: '确定',
                cancelButtonText: '取消',
                type: 'warning'
            })
            
            await completeCooking(order.id)
            ElMessage.success('备餐完成，等待骑手接单')
            order.status = OrderStatus.PICKUP
            
            await refreshData()
        } catch (error: any) {
            if (error !== 'cancel') {
                ElMessage.error(error.message || '操作失败')
            }
        }
    }

    const handleRemind = (order: any) => {
        order.isUrgent = false
        console.log('处理催单', order.orderNo)
        alert(`已提醒后厨优先处理订单 ${order.orderNo}`)
    }

    const viewDetail = (order: any) => {
        currentOrder.value = order
        showDetailDrawer.value = true
    }

    const closeDetailDrawer = () => {
        showDetailDrawer.value = false
        currentOrder.value = null
    }

    return {
        showRejectModal,
        showDetailDrawer,
        rejectReason,
        currentOrder,
        getStatusClass,
        getStatusText,
        handleAccept,
        openRejectModal,
        confirmReject,
        closeRejectModal,
        printReceipt,
        handleCookComplete,
        handleRemind,
        viewDetail,
        closeDetailDrawer,
        setRefreshCallback
    }
}