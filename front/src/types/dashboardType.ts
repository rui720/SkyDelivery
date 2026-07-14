export interface DashboardStats {
  todayRevenue: number
  revenueTrend: number
  todayOrders: number
  ordersTrend: number
  todayUsers: number
  usersTrend: number
  completionRate: number
  rateTrend: number
}

export interface OrderTrend {
  date: string
  orderCount: number
  amount: number
}

export interface OrderStatus {
  status: number
  statusName: string
  count: number
}

export interface DishRanking {
  rank: number
  name: string
  sales: number
}
