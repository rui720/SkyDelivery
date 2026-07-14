// api/employee.ts
import request from '@/utils/request'

const BASE_URL = '/api/employee'

// 分页查询员工列表
export interface EmployeeQueryParams {
    keyword?: string      // 姓名/用户名
    status?: number | ''  // 状态
    pageNum: number
    pageSize: number
}

export function getEmployeePage(params: EmployeeQueryParams) {
    return request({
        url: `${BASE_URL}/page`,
        method: 'get',
        params
    })
}

// 获取员工详情（编辑时调用）
export function getEmployeeDetail(id: number) {
    return request({
        url: `${BASE_URL}/detail/${id}`,
        method: 'get'
    })
}

// 新增员工
export interface EmployeeSaveData {
    id?: number
    name: string
    username: string
    password?: string
    phone: string
    sex: string
    idNumber?: string
    status?: number
    role?: number
}

export function addEmployee(data: EmployeeSaveData) {
    return request({
        url: BASE_URL,
        method: 'post',
        data
    })
}

// 编辑员工
export function updateEmployee(data: EmployeeSaveData) {
    return request({
        url: BASE_URL,
        method: 'put',
        data
    })
}

// 删除员工
export function deleteEmployee(id: number) {
    return request({
        url: `${BASE_URL}/${id}`,
        method: 'delete'
    })
}

// 重置密码
export function resetEmployeePassword(id: number, newPassword: string) {
    return request({
        url: `${BASE_URL}/reset-password`,
        method: 'put',
        data: { id, newPassword }
    })
}

// 切换员工状态
export function toggleEmployeeStatus(id: number, status: number) {
    return request({
        url: `${BASE_URL}/status/${id}`,
        method: 'put',
        params: { status }
    })
}