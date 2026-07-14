import request from '@/utils/request'

const BASE_URL = '/api/dish'

export interface DishQueryParams {
    name?: string
    categoryId?: number | ''
    status?: number | ''
    page: number
    size: number
}

export function getDishPage(params: DishQueryParams) {
    return request({
        url: `${BASE_URL}/page`,
        method: 'get',
        params
    })
}

export function getDishDetail(id: number) {
    return request({
        url: `${BASE_URL}/detail/${id}`,
        method: 'get'
    })
}

export interface DishSaveData {
    id?: number
    name: string
    categoryId: number
    price: number
    image?: string
    description?: string
    status?: number
    flavors?: string[]
}

export function addDish(data: DishSaveData) {
    return request({
        url: BASE_URL,
        method: 'post',
        data
    })
}

export function updateDish(data: DishSaveData) {
    return request({
        url: BASE_URL,
        method: 'put',
        data
    })
}

export function deleteDish(id: number) {
    return request({
        url: `${BASE_URL}/${id}`,
        method: 'delete'
    })
}

export function toggleDishStatus(id: number, status: number) {
    return request({
        url: `${BASE_URL}/status/${id}`,
        method: 'put',
        params: { status }
    })
}

export interface DishListItem {
    id: number
    name: string
    categoryId: number
    categoryName: string
    price: number
    image: string
    description: string
    status: number
    flavors: string[]
    createTime: string
    updateTime: string
}

export function getDishList(params?: { name?: string; categoryId?: number; status?: number }) {
    return request({
        url: `${BASE_URL}/list`,
        method: 'get',
        params
    })
}
