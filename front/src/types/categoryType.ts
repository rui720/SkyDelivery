export interface CategoryListItem {
  id: number
  type: number
  name: string
  sort: number
  status: number
  createTime: string
  updateTime: string
}

export interface CategoryFormData {
  id?: number
  name: string
  type: number
  sort?: number
  status?: number
}

export interface PageResult<T> {
  records: T[]
  total: number
  current: number
  size: number
}
