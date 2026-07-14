import request from '@/utils/request'

export interface SetmealQueryParams {
  name?: string
  categoryId?: number
  status?: number
  page?: number
  size?: number
}

export interface SetmealDishData {
  id?: number
  dishId?: number
  name?: string
  price?: number
  copies?: number
}

export interface SetmealSaveParams {
  id?: number
  name: string
  categoryId: number
  price: number
  image?: string
  description?: string
  status?: number
  setmealDishes?: SetmealDishData[]
}

export const getSetmealPage = (params: SetmealQueryParams) => {
  return request({
    url: '/api/setmeal/page',
    method: 'get',
    params
  })
}

export const getSetmealDetail = (id: number) => {
  return request({
    url: `/api/setmeal/detail/${id}`,
    method: 'get'
  })
}

export const addSetmeal = (data: SetmealSaveParams) => {
  return request({
    url: '/api/setmeal',
    method: 'post',
    data
  })
}

export const updateSetmeal = (data: SetmealSaveParams) => {
  return request({
    url: '/api/setmeal',
    method: 'put',
    data
  })
}

export const deleteSetmeal = (id: number) => {
  return request({
    url: `/api/setmeal/${id}`,
    method: 'delete'
  })
}

export const toggleSetmealStatus = (id: number, status: number) => {
  return request({
    url: `/api/setmeal/status/${id}`,
    method: 'put',
    params: { status }
  })
}
