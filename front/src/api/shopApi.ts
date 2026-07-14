import request from '@/utils/request'

const BASE_URL = '/api/admin/shop'

export function getShopStatus() {
    return request({
        url: `${BASE_URL}/status`,
        method: 'get'
    })
}

export function setShopStatus(status: number) {
    return request({
        url: `${BASE_URL}/status`,
        method: 'put',
        data: { status }
    })
}
