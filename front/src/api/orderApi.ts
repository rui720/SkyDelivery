import request from '@/utils/request'

export function getOrderList(params: {
    page?: number
    pageSize?: number
    keyword?: string
    status?: number
    date?: string
    within24h?: boolean
    refundStatus?: number
}) {
    return request({
        url: '/api/order/page',
        method: 'get',
        params
    })
}

export function getOrderRecordList(params: {
    page?: number
    pageSize?: number
    keyword?: string
    status?: number
    startDate?: string
    endDate?: string
    minAmount?: number
    maxAmount?: number
    dishType?: number
}) {
    return request({
        url: '/api/order/record/page',
        method: 'get',
        params
    })
}

export function getOrderStatusStatistics(within24h: boolean = true) {
    return request({
        url: '/api/order/status',
        method: 'get',
        params: { within24h }
    })
}

export function acceptOrder(id: number) {
    return request({
        url: `/api/order/accept/${id}`,
        method: 'put'
    })
}

export function rejectOrder(orderId: number, reason: string) {
    return request({
        url: `/api/order/reject/${orderId}`,
        method: 'put',
        data: { reason }
    })
}

export function completeCooking(orderId: number) {
    return request({
        url: `/api/order/complete-cooking/${orderId}`,
        method: 'put'
    })
}

export function startDelivery(orderId: number) {
    return request({
        url: `/api/order/start-delivery/${orderId}`,
        method: 'put'
    })
}

export function completeDelivery(orderId: number) {
    return request({
        url: `/api/order/complete-delivery/${orderId}`,
        method: 'put'
    })
}

export function refundOrder(orderId: number, reason: string) {
    return request({
        url: `/api/order/refund/${orderId}`,
        method: 'put',
        data: { reason }
    })
}

export function approveRefund(orderId: number) {
    return request({
        url: `/api/order/refund/approve/${orderId}`,
        method: 'put'
    })
}

export function approveRefundWithPickup(orderId: number) {
    return request({
        url: `/api/order/refund/pickup/${orderId}`,
        method: 'put'
    })
}

export function rejectRefund(orderId: number, reason: string) {
    return request({
        url: `/api/order/refund/reject/${orderId}`,
        method: 'put',
        data: { reason }
    })
}

export function replyRefund(orderId: number, reply: string) {
    return request({
        url: `/api/order/refund/reply/${orderId}`,
        method: 'put',
        data: { reply }
    })
}