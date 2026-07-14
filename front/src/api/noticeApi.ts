import request from '@/utils/request'

const BASE_URL = '/api/admin/notice'

export function getNoticeList(params?: { type?: number; status?: number }) {
    return request({
        url: `${BASE_URL}/list`,
        method: 'get',
        params
    })
}

export function createNotice(data: { title: string; content: string; type: number; status?: number }) {
    return request({
        url: BASE_URL,
        method: 'post',
        data
    })
}

export function updateNotice(id: number, data: { title: string; content: string; type: number; status?: number }) {
    return request({
        url: `${BASE_URL}/${id}`,
        method: 'put',
        data
    })
}

export function updateNoticeStatus(id: number, status: number) {
    return request({
        url: `${BASE_URL}/status/${id}`,
        method: 'put',
        data: { status }
    })
}

export function deleteNotice(id: number) {
    return request({
        url: `${BASE_URL}/${id}`,
        method: 'delete'
    })
}
