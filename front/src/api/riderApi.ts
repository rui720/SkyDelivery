import request from '@/utils/request'

const BASE_URL = '/api/admin/rider'

export function getRiderPage(params: { page?: number; pageSize?: number; keyword?: string; status?: number }) {
    return request({
        url: `${BASE_URL}/page`,
        method: 'get',
        params
    })
}

export function getRiderDetail(id: number) {
    return request({
        url: `${BASE_URL}/detail/${id}`,
        method: 'get'
    })
}

export function updateRiderStatus(id: number, status: number) {
    return request({
        url: `${BASE_URL}/status/${id}`,
        method: 'put',
        data: { status }
    })
}

export function createRider(data: { username: string; name: string; phone: string; password: string; sex?: string; idNumber?: string }) {
    return request({
        url: BASE_URL,
        method: 'post',
        data
    })
}

export function updateRider(id: number, data: { username?: string; name?: string; phone?: string; password?: string; sex?: string; idNumber?: string }) {
    return request({
        url: `${BASE_URL}/${id}`,
        method: 'put',
        data
    })
}

export function deleteRider(id: number) {
    return request({
        url: `${BASE_URL}/${id}`,
        method: 'delete'
    })
}
