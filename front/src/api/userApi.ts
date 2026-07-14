import request from '@/utils/request'

export interface UserQueryParams {
  name?: string
  phone?: string
  sex?: string
  page?: number
  size?: number
}

export const getUserPage = (params: UserQueryParams) => {
  return request({
    url: '/api/user/page',
    method: 'get',
    params
  })
}

export const getUserDetail = (id: number) => {
  return request({
    url: `/api/user/detail/${id}`,
    method: 'get'
  })
}
