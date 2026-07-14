const { getMyOrders, pickupOrder, completeOrder, getOrderDetail, getUserDeliveryLocation, pickupRefundOrder, completeRefundPickup, getRefundPickupOrders } = require('../../utils/api')

let timeoutTimer = null

Page({
  data: {
    orderList: [],
    loading: false,
    noMore: false,
    page: 1,
    pageSize: 10,
    showDetail: false,
    currentOrder: null,
    showMap: false,
    mapMarkers: [],
    userLocation: null,
    mapLatitude: 39.908860,
    mapLongitude: 116.397390,
    hasUserLocation: false,
    tabType: 0 // 0-配送订单 1-退款取货
  },

  onLoad() {
    const app = getApp()
    if (!app.isLoggedIn()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.loadOrders()
    this.startTimeoutCheck()
  },

  onShow() {
    const app = getApp()
    if (!app.isLoggedIn()) return
    this.loadOrders(true).then(() => {
      // 如果有配送中的订单，启动位置上报
      if (this.data.orderList && this.data.orderList.length > 0) {
        app.startLocationTracking()
      }
    })
  },

  switchTab(e) {
    const type = e.currentTarget.dataset.type
    this.setData({ tabType: type, orderList: [], page: 1, noMore: false })
    this.loadOrders(true)
  },

  onPullDownRefresh() {
    this.loadOrders(true).then(() => {
      wx.stopPullDownRefresh()
    })
  },

  onUnload() {
    if (timeoutTimer) {
      clearInterval(timeoutTimer)
      timeoutTimer = null
    }
  },

  startTimeoutCheck() {
    timeoutTimer = setInterval(() => {
      const list = this.data.orderList
      let hasTimeout = false
      list.forEach(order => {
        if (order.estimatedDeliveryTime) {
          const est = new Date(order.estimatedDeliveryTime.replace(/-/g, '/'))
          const now = new Date()
          const diff = est.getTime() - now.getTime()
          if (diff > 0 && diff < 10 * 60 * 1000 && !order._timeoutWarned) {
            order._timeoutWarned = true
            hasTimeout = true
          }
        }
      })
      if (hasTimeout) {
        this.setData({ orderList: list })
        wx.showToast({ title: '有订单即将超时，请尽快配送！', icon: 'none', duration: 3000 })
      }
    }, 60000)
  },

  async loadOrders(reset) {
    if (this.data.loading) return
    const page = reset ? 1 : this.data.page
    this.setData({ loading: true })

    try {
      let records
      if (this.data.tabType === 1) {
        // 退款取货：查询自己已接单的退款取货任务
        const res = await getMyOrders(page, this.data.pageSize, 1)
        records = (res.records || [])
          .filter(o => o.refundPickupStatus === 1 || o.refundPickupStatus === 2)
          .map(o => ({
            ...o,
            orderTime: this.formatTime(o.orderTime),
            estimatedDeliveryTime: this.formatTime(o.estimatedDeliveryTime),
            pickupTime: this.formatTime(o.pickupTime),
            activeStep: o.refundPickupStatus === 1 ? 0 : (o.refundPickupStatus === 2 ? 1 : 0),
            steps: [
              { text: '已取货' },
              { text: '已送回' }
            ]
          }))
      } else {
        const res = await getMyOrders(page, this.data.pageSize, 1)
        records = (res.records || []).map(o => {
          const activeStep = o.pickupTime ? 1 : 0
          return {
            ...o,
            orderTime: this.formatTime(o.orderTime),
            estimatedDeliveryTime: this.formatTime(o.estimatedDeliveryTime),
            pickupTime: this.formatTime(o.pickupTime),
            activeStep,
            steps: [
              { text: '已取餐' },
              { text: '已送达' }
            ]
          }
        })
      }
      this.setData({
        orderList: reset ? records : this.data.orderList.concat(records),
        page: page + 1,
        noMore: records.length < this.data.pageSize,
        loading: false
      })
    } catch (e) {
      console.error('加载订单失败', e)
      this.setData({ loading: false })
    }
  },

  loadMore() {
    if (this.data.noMore || this.data.loading) return
    this.loadOrders(false)
  },

  async onPickup(e) {
    const id = e.currentTarget.dataset.id
    const isRefund = this.data.tabType === 1
    const res = await new Promise(resolve => {
      wx.showModal({
        title: isRefund ? '确认取货' : '确认取餐',
        content: isRefund ? '确认已从用户处取走退货商品？' : '确认已到店取餐？',
        success: resolve
      })
    })
    if (!res.confirm) return

    try {
      if (isRefund) {
        await pickupRefundOrder(id)
      } else {
        await pickupOrder(id)
      }
      wx.showToast({ title: isRefund ? '取货确认成功' : '取餐确认成功', icon: 'success' })
      const app = getApp()
      if (!isRefund) app.startLocationTracking()
      this.loadOrders(true)
    } catch (e) {
      console.error('操作失败', e)
    }
  },

  async onComplete(e) {
    const id = e.currentTarget.dataset.id
    const isRefund = this.data.tabType === 1
    const res = await new Promise(resolve => {
      wx.showModal({
        title: isRefund ? '确认完成' : '确认送达',
        content: isRefund ? '确认已将商品送回商家？' : '确认已将餐品送达客户？',
        success: resolve
      })
    })
    if (!res.confirm) return

    try {
      if (isRefund) {
        await completeRefundPickup(id)
        wx.showToast({ title: '退货完成', icon: 'success' })
      } else {
        await completeOrder(id)
        wx.showToast({ title: '送达确认成功', icon: 'success' })
        const app = getApp()
        const res2 = await getMyOrders(1, 100, 1)
        if (!res2.records || res2.records.length <= 1) {
          app.stopLocationTracking()
        }
      }
      this.loadOrders(true)
    } catch (e) {
      console.error('操作失败', e)
    }
  },

  callCustomer(e) {
    const phone = e.currentTarget.dataset.phone
    if (phone) {
      wx.makePhoneCall({ phoneNumber: phone })
    } else {
      wx.showToast({ title: '无联系方式', icon: 'none' })
    }
  },

  async viewDetail(e) {
    const order = e.currentTarget.dataset.order
    try {
      const detail = await getOrderDetail(order.id)
      detail.orderTime = this.formatTime(detail.orderTime)
      if (detail.estimatedDeliveryTime) detail.estimatedDeliveryTime = this.formatTime(detail.estimatedDeliveryTime)
      if (detail.pickupTime) detail.pickupTime = this.formatTime(detail.pickupTime)
      this.setData({ showDetail: true, currentOrder: detail })
    } catch (e) {
      console.error('获取详情失败', e)
    }
  },

  hideDetail() {
    this.setData({ showDetail: false, currentOrder: null })
  },

  async showUserLocation(e) {
    const order = e.currentTarget.dataset.order
    wx.showLoading({ title: '获取位置...' })
    try {
      const result = await getUserDeliveryLocation(order.id)
      if (result.hasLocation) {
        const markers = [{
          id: 0,
          latitude: result.latitude,
          longitude: result.longitude,
          title: '配送地址',
          iconPath: '/images/marker.png',
          width: 30,
          height: 40
        }]
        this.setData({
          showMap: true,
          mapMarkers: markers,
          mapLatitude: result.latitude,
          mapLongitude: result.longitude,
          userLocation: result,
          hasUserLocation: true
        })
      } else {
        wx.showToast({ title: '该地址暂无定位信息', icon: 'none' })
      }
    } catch (e) {
      console.error('获取用户位置失败', e)
      wx.showToast({ title: '获取位置失败', icon: 'none' })
    }
    wx.hideLoading()
  },

  hideMap() {
    this.setData({ showMap: false })
  },

  navigateToUser() {
    const loc = this.data.userLocation
    if (!loc) return
    wx.openLocation({
      latitude: loc.latitude,
      longitude: loc.longitude,
      name: loc.address || '配送地址',
      address: loc.address || '',
      scale: 18
    })
  },

  formatTime(timeStr) {
    if (!timeStr) return ''
    if (typeof timeStr === 'string' && timeStr.includes('T')) {
      return timeStr.replace('T', ' ').substring(0, 16)
    }
    return timeStr
  }
})
