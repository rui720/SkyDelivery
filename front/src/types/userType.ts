export interface UserListItem {
  id: number
  openid: string
  name: string
  phone: string
  sex: string
  idNumber: string
  avatar: string
  createTime: string
}

export interface PageResult<T> {
  records: T[]
  total: number
  current: number
  size: number
}
