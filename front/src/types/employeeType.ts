// types/employee.ts

// 员工列表项类型
export interface EmployeeListItem {
    id: number
    name: string
    username: string
    phone: string
    sex: string
    status: number
    role: number
    createTime: string
}

export interface EmployeeDetail {
    id: number
    name: string
    username: string
    phone: string
    sex: string
    idNumber: string
    status: number
    role: number
    createTime: string
    updateTime: string
}

export interface EmployeeFormData {
    id?: number
    name: string
    username: string
    password?: string
    phone: string
    sex: string
    idNumber: string
    status: number
    role?: number
}

// 分页查询结果
export interface PageResult<T> {
    total: number
    records: T[]
    current: number
    size: number
}