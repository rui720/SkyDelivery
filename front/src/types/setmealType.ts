export interface SetmealListItem {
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
}

export interface SetmealDish {
  id?: number
  dishId?: number
  name?: string
  price?: number
  copies?: number
}

export interface SetmealFormData {
  id?: number
  name: string
  categoryId: number
  price: number
  image?: string
  description?: string
  status?: number
  setmealDishes?: SetmealDish[]
  discount?: number
}

export interface PageResult<T> {
  records: T[]
  total: number
  current: number
  size: number
}
