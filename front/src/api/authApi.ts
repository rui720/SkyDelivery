import request from '@/utils/request'

export const loginApi = (username: string, password: string) => {
  return request({
    url: '/api/auth/login',
    method: 'post',
    data: { username, password }
  })
}

export const logoutApi = () => {
  return request({
    url: '/api/auth/logout',
    method: 'post'
  })
}

export const getUserInfoApi = () => {
  return request({
    url: '/api/auth/info',
    method: 'get'
  })
}

export const updateProfileApi = (data: { name: string; phone: string; sex: string; idNumber: string }) => {
  return request({
    url: '/api/auth/profile',
    method: 'put',
    data
  })
}

export const changePasswordApi = (data: { oldPassword: string; newPassword: string }) => {
  return request({
    url: '/api/auth/password',
    method: 'put',
    data
  })
}
