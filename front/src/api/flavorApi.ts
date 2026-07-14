import request from '@/utils/request'

const BASE_URL = '/api/flavor'

export interface FlavorItem {
    id?: number
    name: string
    value?: string
    sort?: number
}

export function getFlavorList() {
    return request({
        url: `${BASE_URL}/list`,
        method: 'get'
    })
}

export function addFlavor(data: { name: string; sort?: number }) {
    return request({
        url: BASE_URL,
        method: 'post',
        data
    })
}

export function updateFlavor(data: FlavorItem) {
    return request({
        url: BASE_URL,
        method: 'put',
        data
    })
}

export function deleteFlavor(id: number) {
    return request({
        url: `${BASE_URL}/${id}`,
        method: 'delete'
    })
}

export function batchDeleteFlavors(ids: number[]) {
    return request({
        url: `${BASE_URL}/batch`,
        method: 'delete',
        data: ids
    })
}

export function batchSortFlavors(flavors: { id: number; sort: number }[]) {
    return request({
        url: `${BASE_URL}/batch/sort`,
        method: 'put',
        data: flavors
    })
}