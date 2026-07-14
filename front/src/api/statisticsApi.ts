import request from '@/utils/request'

export function getStatisticsData(params: {
    mode?: string
    startDate?: string
    endDate?: string
    type?: number
    categoryId?: number
    keyword?: string
}) {
    return request({
        url: '/api/statistics/data',
        method: 'get',
        params
    })
}
