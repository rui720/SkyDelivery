const { getMyOrders, getOrderDetail } = require('../../utils/api')

Page({
  data: {
    activeTab: 0,
    orderList: [],
    loading: false,
    noMore: false,
    page: 1,
    pageSize: 10,
    showDetail: false,
    currentOrder: null
  },

  onLoad() {
    const app = getApp()
    if (!app.isLoggedIn()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.loadOrders()
  },

  onShow() {
    const app = getApp()
    if (!app.isLoggedIn()) return
    this.loadOrders(true)
  },

  onPullDownRefresh() {
    this.loadOrders(true).then(() => {
      wx.stopPullDownRefresh()
    })
  },

  onTabChange(e) {
    this.setData({ activeTab: e.detail.index || 0 })
    this.loadOrders(true)
  },

  async loadOrders(reset) {
    if (this.data.loading) return
    const page = reset ? 1 : this.data.page
    const deliveryStatus = this.data.activeTab === 1 ? 2 : null
    this.setData({ loading: true })

    try {
      const res = await getMyOrders(page, this.data.pageSize, deliveryStatus)
      const records = (res.records || []).map(o => ({
        ...o,
        orderTime: this.formatTime(o.orderTime),
        estimatedDeliveryTime: this.formatTime(o.estimatedDeliveryTime),
        pickupTime: this.formatTime(o.pickupTime),
        actualDeliveryTime: this.formatTime(o.actualDeliveryTime)
      }))
      this.setData({
        orderList: reset ? records : this.data.orderList.concat(records),
        page: page + 1,
        noMore: records.length < this.data.pageSize,
        loading: false
      })
    } catch (e) {
      console.error('加载历史订单失败', e)
      this.setData({ loading: false })
    }
  },

  loadMore() {
    if (this.data.noMore || this.data.loading) return
    this.loadOrders(false)
  },

  async viewDetail(e) {
    const order = e.currentTarget.dataset.order
    try {
      const detail = await getOrderDetail(order.id)
      detail.orderTime = this.formatTime(detail.orderTime)
      if (detail.estimatedDeliveryTime) detail.estimatedDeliveryTime = this.formatTime(detail.estimatedDeliveryTime)
      if (detail.pickupTime) detail.pickupTime = this.formatTime(detail.pickupTime)
      if (detail.actualDeliveryTime) detail.actualDeliveryTime = this.formatTime(detail.actualDeliveryTime)
      this.setData({ showDetail: true, currentOrder: detail })
    } catch (e) {
      console.error('获取详情失败', e)
    }
  },

  hideDetail() {
    this.setData({ showDetail: false, currentOrder: null })
  },

  formatTime(timeStr) {
    if (!timeStr) return ''
    if (typeof timeStr === 'string' && timeStr.includes('T')) {
      return timeStr.replace('T', ' ').substring(0, 16)
    }
    return timeStr
  }
})
