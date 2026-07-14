import request from '@/utils/request'
import type {
  DashboardStats,
  OrderTrend,
  DishRanking,
  BadDishRanking,
  AlertData,
  EfficiencyData
} from '@/types/dashboardType'

// ------------------- 已有接口 -------------------
export const getDashboardStats = () => {
  return request({
    url: '/api/dashboard/stats',
    method: 'get'
  })
  // 返回类型应为 DashboardStats（不含 todayUsers/completionRate 等）
}

export const getOrderTrend = (days: number = 7) => {
  return request({
    url: '/api/dashboard/orderTrend',
    method: 'get',
    params: { days }
  })
}

export const getDishRanking = () => {
  return request({
    url: '/api/dashboard/dishRanking',
    method: 'get'
  })
  // 返回类型应为 DishRanking[]
}

// ------------------- 新增接口 -------------------
// 预警数据（待接单、待退款、催单数）
export const getAlertData = () => {
  return request({
    url: '/api/dashboard/alertData',   // 根据实际后端接口调整
    method: 'get'
  })
  // 返回类型应为 AlertData: { pendingOrders, pendingRefunds, urgentNotes }
}

// 今日运营效率
export const getEfficiencyData = () => {
  return request({
    url: '/api/dashboard/efficiency',  // 示例路径
    method: 'get'
  })
  // 返回类型应为 EfficiencyData: { avgCookTime, avgDeliveryTime, overtimeRate }
}

// 差评排行菜品
export const getBadDishRanking = (top: number = 10) => {
  return request({
    url: '/api/dashboard/badDishRanking',
    method: 'get',
    params: { top }
  })
  // 返回类型应为 BadDishRanking[]
}