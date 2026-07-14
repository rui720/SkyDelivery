import request from '@/utils/request'

const BASE_URL = '/api/admin/coupon'

export function getCouponList() {
    return request({
        url: `${BASE_URL}/list`,
        method: 'get'
    })
}

export function createCoupon(data: {
    name: string; type: number; discount: number; minAmount: number;
    totalCount: number; perLimit: number; startTime: string; endTime: string
}) {
    return request({
        url: BASE_URL,
        method: 'post',
        data
    })
}

export function updateCouponStatus(id: number, status: number) {
    return request({
        url: `${BASE_URL}/status/${id}`,
        method: 'put',
        data: { status }
    })
}

export function deleteCoupon(id: number) {
    return request({
        url: `${BASE_URL}/${id}`,
        method: 'delete'
    })
}

export function updateCoupon(id: number, data: {
    name: string; type: number; discount: number; minAmount: number;
    totalCount: number; perLimit: number; startTime: string; endTime: string; status?: number
}) {
    return request({
        url: `${BASE_URL}/${id}`,
        method: 'put',
        data
    })
}
