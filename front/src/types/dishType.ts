export interface DishListItem {
    id: number
    name: string
    categoryName: string
    categoryId: number
    price: number
    image: string
    description: string
    status: number
    createTime: string
    updateTime: string
    flavors: string[]
}

export interface DishDetail {
    id: number
    name: string
    categoryId: number
    categoryName: string
    price: number
    image: string
    description: string
    status: number
    createTime: string
    updateTime: string
    flavors: string[]
}

export interface DishFormData {
    id?: number
    name: string
    categoryId: number
    price: number
    image?: string
    description?: string
    status: number
    flavors?: string[]
}

export interface PageResult<T> {
    total: number
    records: T[]
    current: number
    size: number
}
