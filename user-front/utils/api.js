const { get, post, put, del } = require('../utils/request')
const CONFIG = require('../utils/config')

const uploadImage = (tempFilePath) => {
  return new Promise((resolve, reject) => {
    const token = wx.getStorageSync('token')
    wx.uploadFile({
      url: CONFIG.BASE_URL + '/api/user/common/upload',
      filePath: tempFilePath,
      name: 'file',
      header: {
        'Authorization': token ? 'Bearer ' + token : ''
      },
      success: (res) => {
        try {
          const data = JSON.parse(res.data)
          if (data.code === 200) {
            resolve(data.data)
          } else {
            reject(data)
          }
        } catch (e) {
          reject(e)
        }
      },
      fail: (err) => {
        reject(err)
      }
    })
  })
}

const getCategoryList = () => get('/api/user/dish/category/list')

const getDishList = (categoryId, name) => {
  const params = {}
  if (categoryId) params.categoryId = categoryId
  if (name) params.name = name
  return get('/api/user/dish/list', params)
}

const getDishDetail = (id) => get('/api/user/dish/detail/' + id)

const getCartList = () => get('/api/user/cart/list')

const addToCart = (data) => post('/api/user/cart/add', data)

const updateCartItem = (data) => put('/api/user/cart/update', data)

const removeCartItem = (id) => del('/api/user/cart/remove/' + id)

const clearCart = () => del('/api/user/cart/clear')

const getOrderList = (page, pageSize, status) => {
  const params = { page, pageSize }
  if (status) params.status = status
  return get('/api/user/order/page', params)
}

const getOrderDetail = (id) => get('/api/user/order/detail/' + id)

const submitOrder = (data) => post('/api/user/order/submit', data)

const cancelOrder = (id) => put('/api/user/order/cancel/' + id)

const repetitionOrder = (id) => post('/api/user/order/repetition/' + id)

const getAddressList = () => get('/api/user/address/list')

const getDefaultAddress = () => get('/api/user/address/default')

const getAddressDetail = (id) => get('/api/user/address/detail/' + id)

const addAddress = (data) => post('/api/user/address', data)

const updateAddress = (data) => put('/api/user/address', data)

const deleteAddress = (id) => del('/api/user/address/' + id)

const setDefaultAddress = (id) => put('/api/user/address/default/' + id)

const wxLogin = (code) => post('/api/user/wx/login', { code })

const phoneLogin = (phone, code) => post('/api/user/phone/login', { phone, code })

const sendSmsCode = (phone) => post('/api/user/sms/send-code', { phone })

const getUserInfo = () => get('/api/user/user-info')

const getRiderLocation = (orderId) => get('/api/user/order/rider-location/' + orderId)

const getShopStatus = () => get('/api/user/shop/status')

const getSetmealList = (categoryId) => {
  const params = {}
  if (categoryId) params.categoryId = categoryId
  return get('/api/user/setmeal/list', params)
}

const getSetmealDetail = (id) => get('/api/user/setmeal/detail/' + id)

const addFavorite = (data) => post('/api/user/favorite/add', data)

const removeFavorite = (data) => del('/api/user/favorite/remove', data)

const checkFavorite = (dishId, setmealId) => {
  const params = {}
  if (dishId) params.dishId = dishId
  if (setmealId) params.setmealId = setmealId
  return get('/api/user/favorite/check', params)
}

const batchCheckFavorite = (ids) => get('/api/user/favorite/batch-check', { ids })

const getFavoriteList = () => get('/api/user/favorite/list')

const getFavoriteDishList = () => get('/api/user/dish/favorite/list')

const getFavoriteSetmealList = () => get('/api/user/setmeal/favorite/list')

const submitReview = (data) => post('/api/user/review/submit', data)

const updateReview = (data) => put('/api/user/review/update', data)

const getReviewList = (dishId, orderId) => {
  const params = {}
  if (dishId) params.dishId = dishId
  if (orderId) params.orderId = orderId
  return get('/api/user/review/list', params)
}

const getReviewDetail = (id) => get('/api/user/review/detail/' + id)

const getMyCoupons = (status) => {
  const params = {}
  if (status !== undefined) params.status = status
  return get('/api/user/coupon/my', params)
}

const receiveCoupon = (couponId) => post('/api/user/coupon/receive/' + couponId)

const autoReceiveCoupons = () => post('/api/user/coupon/auto-receive')

const getPaymentForm = (orderId) => get('/api/user/payment/form/' + orderId)

const queryPaymentStatus = (orderId) => get('/api/user/payment/status/' + orderId)

const getNoticeList = (type) => {
  const params = {}
  if (type !== undefined) params.type = type
  return get('/api/user/notice/list', params)
}

const applyRefund = (orderId, reason, images) => put('/api/user/order/refund/' + orderId, { reason, images })

const getRefundOrderList = (page, pageSize) => get('/api/user/order/refund/list', { page, pageSize })

module.exports = {
  uploadImage,
  getCategoryList,
  getDishList,
  getDishDetail,
  getCartList,
  addToCart,
  updateCartItem,
  removeCartItem,
  clearCart,
  getOrderList,
  getOrderDetail,
  submitOrder,
  cancelOrder,
  repetitionOrder,
  getAddressList,
  getDefaultAddress,
  getAddressDetail,
  addAddress,
  updateAddress,
  deleteAddress,
  setDefaultAddress,
  wxLogin,
  phoneLogin,
  sendSmsCode,
  getUserInfo,
  getRiderLocation,
  getShopStatus,
  getSetmealList,
  getSetmealDetail,
  addFavorite,
  removeFavorite,
  checkFavorite,
  batchCheckFavorite,
  getFavoriteList,
  getFavoriteDishList,
  getFavoriteSetmealList,
  submitReview,
  updateReview,
  getReviewList,
  getReviewDetail,
  getMyCoupons,
  receiveCoupon,
  getPaymentForm,
  queryPaymentStatus,
  getNoticeList,
  applyRefund,
  getRefundOrderList,
  autoReceiveCoupons
}