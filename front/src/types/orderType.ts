// 订单状态枚举
export enum OrderStatus {
    PENDING = 1,      // 待接单
    COOKING = 2,      // 备餐中
    PICKUP = 3,       // 待取餐
    DELIVERING = 4,   // 派送中
    COMPLETED = 5,    // 已完成
    CANCELLED = 6     // 已取消
}

export interface OrderStatusData{
    total: number,
    pending: number,
    cooking: number,
    pickup: number,
    delivering: number,
    completed: number
    cancelled: number
}

// 订单明细项
export interface OrderDetailItem {
    id: number
    name: string
    flavor?: string
    price: number
    number: number
    amount: number
}

// 订单数据
export interface Order {
    id: number
    orderNo: string
    orderTime: string
    userName: string
    userPhone: string
    address: string
    addressRemark?: string
    remark?: string
    totalAmount: number
    status: OrderStatus
    isUrgent: boolean
    payMethod: string
    riderName?: string
    riderPhone?: string
    cancelReason?: string
    details: OrderDetailItem[]
}

// 订单统计数据
export interface OrderStatistics {
    total: number
    pending: number
    cooking: number
    pickup: number
    delivering: number
    completed: number
}

// 搜索参数
export interface SearchParams {
    keyword: string
    status: string
    date: string
}