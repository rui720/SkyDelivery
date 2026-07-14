import request from '@/utils/request'

const BASE_URL = '/api/admin/review'

export function getReviewList(params?: { dishId?: number; orderId?: number; rating?: number; hasReply?: boolean; page?: number; size?: number }) {
    return request({
        url: `${BASE_URL}/list`,
        method: 'get',
        params
    })
}

export function getReviewDetail(id: number) {
    return request({
        url: `${BASE_URL}/detail/${id}`,
        method: 'get'
    })
}

export function replyReview(id: number, reply: string) {
    return request({
        url: `${BASE_URL}/reply/${id}`,
        method: 'post',
        data: { reply }
    })
}
