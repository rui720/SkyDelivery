const { getOrderList, cancelOrder, repetitionOrder, getRiderLocation, applyRefund, uploadImage, getRefundOrderList } = require('../../utils/api')
const orderWebSocket = require('../../utils/websocket')

Page({
  data: {
    activeTab: '0',
    orderList: [],
    page: 1,
    pageSize: 10,
    loading: false,
    noMore: false,
    showDetailModal: false,
    currentOrder: null,
    showRiderMap: false,
    riderLocation: null,
    mapLatitude: 39.908823,
    mapLongitude: 116.397470,
    riderMarkers: [],
    locationPollingTimer: null,
    showRefundPopup: false,
    refundReason: '',
    refundImages: [],
    refundSubmitting: false,
    refundTargetOrder: null
  },

  onShow() {
    const app = getApp()
    if (!app.isLoggedIn()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.setData({ page: 1, orderList: [], noMore: false })
    this.loadOrders()
    this.connectWebSocket()
  },

  onUnload() {
    orderWebSocket.removeHandler(this._boundWsHandler)
    this.stopLocationPolling()
  },

  connectWebSocket() {
    orderWebSocket.connect()
    this._boundWsHandler = this.wsHandler.bind(this)
    orderWebSocket.addHandler(this._boundWsHandler)
  },

  wsHandler(data) {
    if (data.type === 'ORDER_STATUS_CHANGE') {
      this.handleOrderStatusChange(data.data)
    } else if (data.type === 'ORDER_CANCELLED') {
      wx.showToast({ title: '订单已被取消', icon: 'none' })
      const list = this.data.orderList
      const index = list.findIndex(o => o.id === data.data.orderId)
      if (index !== -1) {
        this.setData({
          [`orderList[${index}].status`]: 6,
          [`orderList[${index}].statusText`]: '已取消'
        })
      }
    } else if (data.type === 'RIDER_LOCATION') {
      this.handleRiderLocation(data.data)
    } else if (data.type === 'REFUND_PICKUP_STATUS') {
      const statusInfo = data.data
      const orderId = statusInfo.orderId
      const list = this.data.orderList
      const index = list.findIndex(o => o.id === orderId)
      if (index !== -1) {
        this.setData({
          [`orderList[${index}].refundPickupStatus`]: statusInfo.status,
          [`orderList[${index}].statusText`]: statusInfo.statusText || '退款处理中'
        })
      }
      wx.showToast({ title: statusInfo.statusText || '退款状态更新', icon: 'none', duration: 3000 })
    }
  },

  handleOrderStatusChange(statusInfo) {
    const orderId = statusInfo.orderId
    const list = this.data.orderList
    const index = list.findIndex(o => o.id === orderId)

    if (index !== -1) {
      const updates = {
        [`orderList[${index}].status`]: statusInfo.status,
        [`orderList[${index}].statusText`]: statusInfo.statusText
      }
      if (statusInfo.reason) {
        updates[`orderList[${index}].cancelReason`] = statusInfo.reason
      }
      this.setData(updates)
    } else {
      this.setData({ page: 1, orderList: [], noMore: false })
      this.loadOrders()
    }

    if (statusInfo.status === 6 && statusInfo.statusText === '商家已拒单') {
      wx.showModal({
        title: '订单被拒',
        content: '商家已拒绝您的订单' + (statusInfo.reason ? '，原因：' + statusInfo.reason : ''),
        showCancel: false,
        confirmText: '我知道了'
      })
    } else if (statusInfo.status === 6 && statusInfo.statusText === '退款已同意') {
      wx.showToast({
        title: '退款已通过',
        icon: 'success',
        duration: 3000
      })
    } else if (statusInfo.status === 6 && statusInfo.statusText === '退款已拒绝') {
      wx.showModal({
        title: '退款被拒绝',
        content: '商家拒绝了您的退款申请' + (statusInfo.reason ? '，原因：' + statusInfo.reason : ''),
        showCancel: false,
        confirmText: '我知道了'
      })
    } else if (statusInfo.status === 2) {
      wx.showToast({
        title: '商家已接单，正在备餐',
        icon: 'none',
        duration: 3000
      })
    } else if (statusInfo.status === 3) {
      wx.showToast({
        title: '备餐完成，等待骑手取餐',
        icon: 'none',
        duration: 3000
      })
    } else if (statusInfo.status === 4 && statusInfo.riderName) {
      wx.showToast({
        title: `骑手${statusInfo.riderName}已接单`,
        icon: 'none',
        duration: 3000
      })
    } else if (statusInfo.status === 5) {
      wx.showToast({
        title: '订单已送达',
        icon: 'success',
        duration: 2000
      })
    }
  },

  handleRiderLocation(locationData) {
    if (!this.data.showRiderMap) return
    const markers = [{
      id: 1,
      latitude: locationData.lat,
      longitude: locationData.lng,
      width: 40,
      height: 40,
      iconPath: '/images/marker.png',
      callout: {
        content: '骑手位置',
        color: '#fff',
        bgColor: '#1989fa',
        borderRadius: 6,
        padding: 6,
        display: 'ALWAYS'
      }
    }]
    this.setData({
      mapLatitude: locationData.lat,
      mapLongitude: locationData.lng,
      riderMarkers: markers
    })
  },

  onPullDownRefresh() {
    this.setData({ page: 1, orderList: [], noMore: false })
    this.loadOrders()
    wx.stopPullDownRefresh()
  },

  async loadOrders() {
    if (this.data.loading || this.data.noMore) return

    this.setData({ loading: true })
    try {
      const status = this.data.activeTab === '0' ? null : parseInt(this.data.activeTab)
      const data = await getOrderList(this.data.page, this.data.pageSize, status)
      const records = data.records || []

      // 为每条订单预计算是否显示退款按钮
      records.forEach(o => {
        o._canRefund = this._checkCanRefund(o)
      })

      this.setData({
        orderList: this.data.page === 1 ? records : this.data.orderList.concat(records),
        noMore: records.length < this.data.pageSize,
        loading: false
      })
    } catch (e) {
      console.error('加载订单失败', e)
      this.setData({ loading: false })
    }
  },

  onTabChange(e) {
    this.setData({
      activeTab: e.detail.name,
      page: 1,
      orderList: [],
      noMore: false
    })
    this.loadOrders()
  },

  loadMore() {
    if (this.data.noMore || this.data.loading) return
    this.setData({ page: this.data.page + 1 })
    this.loadOrders()
  },

  showDetail(e) {
    const order = e.currentTarget.dataset.order
    this.setData({
      showDetailModal: true,
      currentOrder: order
    })
  },

  hideDetail() {
    this.setData({ showDetailModal: false, currentOrder: null })
  },

  async showRiderLocationMap(e) {
    const orderId = e.currentTarget.dataset.id
    this.setData({ showRiderMap: true })

    try {
      const location = await getRiderLocation(orderId)
      if (location.hasLocation) {
        this.setData({
          mapLatitude: location.lat,
          mapLongitude: location.lng,
          riderMarkers: [{
            id: 1,
            latitude: location.lat,
            longitude: location.lng,
            width: 40,
            height: 40,
            callout: {
              content: '骑手位置',
              color: '#fff',
              bgColor: '#1989fa',
              borderRadius: 6,
              padding: 6,
              display: 'ALWAYS'
            }
          }]
        })
      }
    } catch (e) {
      console.error('获取骑手位置失败', e)
    }

    this.startLocationPolling(orderId)
  },

  startLocationPolling(orderId) {
    this.stopLocationPolling()
    this.data.locationPollingTimer = setInterval(async () => {
      try {
        const location = await getRiderLocation(orderId)
        if (location.hasLocation) {
          this.setData({
            mapLatitude: location.lat,
            mapLongitude: location.lng,
            riderMarkers: [{
              id: 1,
              latitude: location.lat,
              longitude: location.lng,
              width: 40,
              height: 40,
              callout: {
                content: '骑手位置',
                color: '#fff',
                bgColor: '#1989fa',
                borderRadius: 6,
                padding: 6,
                display: 'ALWAYS'
              }
            }]
          })
        }
      } catch (e) {
        console.error('轮询骑手位置失败', e)
      }
    }, 10000)
  },

  stopLocationPolling() {
    if (this.data.locationPollingTimer) {
      clearInterval(this.data.locationPollingTimer)
      this.data.locationPollingTimer = null
    }
  },

  hideRiderMap() {
    this.setData({ showRiderMap: false, riderMarkers: [] })
    this.stopLocationPolling()
  },

  cancelOrder(e) {
    const id = e.currentTarget.dataset.id
    wx.showModal({
      title: '取消订单',
      content: '确定取消该订单吗？取消后无法恢复。',
      success: async (res) => {
        if (res.confirm) {
          try {
            await cancelOrder(id)
            wx.showToast({ title: '订单已取消', icon: 'success', duration: 2000 })
            const list = this.data.orderList
            const index = list.findIndex(o => o.id === id)
            if (index !== -1) {
              this.setData({
                [`orderList[${index}].status`]: 6,
                [`orderList[${index}].statusText`]: '用户取消',
                [`orderList[${index}].cancelReason`]: '用户取消'
              })
            }
          } catch (e) {
            console.error('取消订单失败', e)
            wx.showToast({ title: '取消失败', icon: 'none' })
          }
        }
      }
    })
  },

  async repetition(e) {
    const id = e.currentTarget.dataset.id
    try {
      await repetitionOrder(id)
      wx.showToast({ title: '已加入购物车', icon: 'success' })
      wx.switchTab({ url: '/pages/cart/cart' })
    } catch (e) {
      console.error('再来一单失败', e)
    }
  },

  goReview(e) {
    const id = e.currentTarget.dataset.id
    wx.navigateTo({ url: '/pages/review/review?orderId=' + id })
  },

  goReviewFromDetail(e) {
    const id = e.currentTarget.dataset.id
    this.hideDetail()
    wx.navigateTo({ url: '/pages/review/review?orderId=' + id })
  },

  previewReviewImage(e) {
    const url = e.currentTarget.dataset.url
    const images = this.data.currentOrder.review.images.split(',')
    wx.previewImage({ current: url, urls: images })
  },

  _checkCanRefund(order) {
    if (!order) return false
    if (order.refundStatus !== undefined && order.refundStatus !== null && order.refundStatus !== '') return false
    if (order.status === 6 || order.status === 1) return false
    if (order.status === 5) {
      if (!order.actualDeliveryTime) return true
      try {
        // 直接解析 ISO 格式：2026-06-25T15:46:27
        const delivered = new Date(order.actualDeliveryTime)
        const now = new Date()
        const diffHours = (now.getTime() - delivered.getTime()) / (1000 * 60 * 60)
        return diffHours <= 12
      } catch (_) { return true }
    }
    return order.status === 2 || order.status === 3 || order.status === 4
  },

  canRefund(order) {
    // WXML 中直接调用此方法不可靠，改用预计算的 _canRefund 字段
    return order ? order._canRefund : false
  },

  showRefundPopup(e) {
    const order = e.currentTarget.dataset.order
    this.setData({
      showRefundPopup: true,
      refundReason: '',
      refundImages: [],
      refundSubmitting: false,
      refundTargetOrder: order
    })
  },

  hideRefundPopup() {
    this.setData({ showRefundPopup: false, refundReason: '', refundImages: [], refundSubmitting: false, refundTargetOrder: null })
  },

  onRefundReasonInput(e) {
    this.setData({ refundReason: e.detail.value })
  },

  async chooseRefundImage() {
    const count = 5 - this.data.refundImages.length
    try {
      const res = await wx.chooseMedia({
        count,
        mediaType: ['image'],
        sourceType: ['album', 'camera'],
        sizeType: ['compressed']
      })
      const files = res.tempFiles || []
      if (files.length === 0) return
      wx.showLoading({ title: '上传中...' })
      const uploadedUrls = []
      for (const file of files) {
        const url = await uploadImage(file.tempFilePath)
        uploadedUrls.push(url)
      }
      wx.hideLoading()
      this.setData({
        refundImages: [...this.data.refundImages, ...uploadedUrls]
      })
    } catch (e) {
      wx.hideLoading()
      console.error('上传图片失败', e)
      wx.showToast({ title: '上传图片失败', icon: 'none' })
    }
  },

  removeRefundImage(e) {
    const index = e.currentTarget.dataset.index
    const images = this.data.refundImages
    images.splice(index, 1)
    this.setData({ refundImages: [...images] })
  },

  async submitRefund() {
    const reason = this.data.refundReason
    const images = this.data.refundImages
    const order = this.data.refundTargetOrder
    if (!reason || reason.trim().length === 0) {
      wx.showToast({ title: '请填写退款原因', icon: 'none' })
      return
    }
    if (!order) return
    this.setData({ refundSubmitting: true })
    try {
      await applyRefund(order.id, reason.trim(), images.join(','))
      wx.showToast({ title: '退款申请已提交', icon: 'success' })
      this.hideRefundPopup()
      // 刷新列表
      this.setData({ page: 1, orderList: [], noMore: false })
      this.loadOrders()
    } catch (e) {
      console.error('申请退款失败', e)
      const msg = (e && (e.msg || e.errMsg)) || '申请退款失败'
      wx.showToast({ title: msg, icon: 'none' })
    } finally {
      this.setData({ refundSubmitting: false })
    }
  },

  getStatusType(status) {
    const map = {
      1: 'warning',
      2: 'primary',
      3: 'primary',
      4: 'primary',
      5: 'success',
      6: 'danger'
    }
    return map[status] || 'default'
  },

  getRefundPickupText(status) {
    const map = { 0: '待骑手接单取货', 1: '骑手已接单', 2: '骑手正在送回', 3: '商品已回收' }
    return map[status] || '退款审核中'
  }
})
