import request from '@/utils/request'

export interface CategoryQueryParams {
  name?: string
  type?: number
  status?: number
  page?: number
  size?: number
}

export interface CategorySaveParams {
  id?: number
  name: string
  type: number
  sort?: number
  status?: number
}

export const getCategoryList = (params?: { type?: number; status?: number }) => {
  return request({
    url: '/api/category/list',
    method: 'get',
    params
  })
}

export const getCategoryPage = (params: CategoryQueryParams) => {
  return request({
    url: '/api/category/page',
    method: 'get',
    params
  })
}

export const getCategoryDetail = (id: number) => {
  return request({
    url: `/api/category/detail/${id}`,
    method: 'get'
  })
}

export const addCategory = (data: CategorySaveParams) => {
  return request({
    url: '/api/category',
    method: 'post',
    data
  })
}

export const updateCategory = (data: CategorySaveParams) => {
  return request({
    url: '/api/category',
    method: 'put',
    data
  })
}

export const deleteCategory = (id: number) => {
  return request({
    url: `/api/category/${id}`,
    method: 'delete'
  })
}

export const toggleCategoryStatus = (id: number, status: number) => {
  return request({
    url: `/api/category/status/${id}`,
    method: 'put',
    params: { status }
  })
}
