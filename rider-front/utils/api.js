const { get, post, put } = require('../utils/request')

// 登录（骑手为正式员工，使用用户名+密码登录）
const riderLogin = (username, password) => post('/api/rider/login', { username, password })
const riderLogout = () => post('/api/rider/logout')

// 骑手信息
const getRiderInfo = () => get('/api/rider/info')
const updateRiderStatus = (status) => put('/api/rider/status', { status })
const getRiderStat = () => get('/api/rider/stat')
const updateProfile = (data) => put('/api/rider/profile', data)

// 订单相关
const getAvailableOrders = (page, pageSize) => get('/api/rider/order/available', { page, pageSize })
const getMyOrders = (page, pageSize, deliveryStatus) => {
  const params = { page, pageSize }
  if (deliveryStatus !== undefined && deliveryStatus !== null) params.deliveryStatus = deliveryStatus
  return get('/api/rider/order/my', params)
}
const getOrderDetail = (id) => get('/api/rider/order/detail/' + id)
const acceptOrder = (id) => put('/api/rider/order/accept/' + id)
const pickupOrder = (id) => put('/api/rider/order/pickup/' + id)
const deliverOrder = (id) => put('/api/rider/order/deliver/' + id)
const completeOrder = (id) => put('/api/rider/order/complete/' + id)
const getUserDeliveryLocation = (orderId) => get('/api/rider/order/user-location/' + orderId)

// 收入相关
const getIncome = () => get('/api/rider/income')
const withdraw = (amount) => post('/api/rider/withdraw', { amount })

// 异常上报
const reportException = (data) => post('/api/rider/exception', data)

// 退款取货
const getRefundPickupOrders = (page, pageSize) => get('/api/rider/refund-pickup/available', { page, pageSize })
const acceptRefundPickup = (id) => put('/api/rider/refund-pickup/accept/' + id)
const pickupRefundOrder = (id) => put('/api/rider/refund-pickup/pickup/' + id)
const completeRefundPickup = (id) => put('/api/rider/refund-pickup/complete/' + id)

module.exports = {
  riderLogin,
  riderLogout,
  getRiderInfo,
  updateRiderStatus,
  getRiderStat,
  updateProfile,
  getAvailableOrders,
  getMyOrders,
  getOrderDetail,
  acceptOrder,
  pickupOrder,
  deliverOrder,
  completeOrder,
  getUserDeliveryLocation,
  getIncome,
  withdraw,
  reportException,
  getRefundPickupOrders,
  acceptRefundPickup,
  pickupRefundOrder,
  completeRefundPickup
}
