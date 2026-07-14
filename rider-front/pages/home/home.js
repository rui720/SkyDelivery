const { getAvailableOrders, acceptOrder, getRiderStat, updateRiderStatus, getOrderDetail, getRefundPickupOrders, acceptRefundPickup } = require('../../utils/api')
const riderWebSocket = require('../../utils/websocket')

Page({
  data: {
    orderList: [],
    stat: {},
    onlineStatus: false,
    loading: false,
    refreshing: false,
    noMore: false,
    page: 1,
    pageSize: 10,
    showDetail: false,
    currentOrder: null,
    tabType: 0 // 0-配送订单 1-退款取货
  },

  onLoad() {
    const app = getApp()
    if (!app.isLoggedIn()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.loadStat()
    this.loadOrders()
    this._initWebSocket()
  },

  onShow() {
    const app = getApp()
    if (!app.isLoggedIn()) return
    this.loadStat()
    this.loadOrders(true)
    this._initWebSocket()
  },

  onUnload() {
    riderWebSocket.removeHandler(this._wsHandler)
  },

  onHide() {
  },

  switchTab(e) {
    const type = e.currentTarget.dataset.type
    this.setData({ tabType: type, orderList: [], page: 1, noMore: false })
    this.loadOrders(true)
  },

  _initWebSocket() {
    riderWebSocket.connect()
    if (!this._wsHandler) {
      this._wsHandler = (data) => {
        const type = data.type
        if (type === 'NEW_ORDER' || type === 'NEW_ORDER_AVAILABLE') {
          wx.vibrateLong()
          const bar = this.selectComponent('#notificationBar')
          if (bar) {
            bar.show('有新的待接订单，请及时查看！')
          }
          if (this.data.tabType === 0) this.loadOrders(true)
          this.loadStat()
        } else if (type === 'REFUND_PICKUP_REQUEST') {
          wx.vibrateLong()
          const bar = this.selectComponent('#notificationBar')
          if (bar) {
            bar.show('有新的退款取货订单，请及时查看！')
          }
          if (this.data.tabType === 1) this.loadOrders(true)
          this.loadStat()
        } else if (type === 'ORDER_STATUS_CHANGE' || type === 'REFUND_PICKUP_STATUS') {
          const text = data.data && data.data.statusText ? data.data.statusText : ''
          const bar = this.selectComponent('#notificationBar')
          if (bar && text) {
            bar.show('订单状态更新: ' + text)
          }
          this.loadOrders(true)
          this.loadStat()
        } else if (type === 'ORDER_CANCELLED') {
          const bar = this.selectComponent('#notificationBar')
          if (bar) {
            bar.show('订单已被取消')
          }
          this.loadOrders(true)
          this.loadStat()
        } else if (type === 'ORDER_TIMEOUT') {
          const bar = this.selectComponent('#notificationBar')
          if (bar) {
            bar.show('订单已超时')
          }
          this.loadOrders(true)
          this.loadStat()
        }
      }
      riderWebSocket.addHandler(this._wsHandler)
    }
  },

  async onRefresh() {
    this.setData({ refreshing: true })
    await this.loadStat()
    await this.loadOrders(true)
    this.setData({ refreshing: false })
  },

  async loadStat() {
    try {
      const stat = await getRiderStat()
      this.setData({ stat })
    } catch (e) {
      console.error('加载统计失败', e)
    }
  },

  async loadOrders(reset) {
    if (this.data.loading) return
    const page = reset ? 1 : this.data.page
    this.setData({ loading: true })

    try {
      const res = this.data.tabType === 1
        ? await getRefundPickupOrders(page, this.data.pageSize)
        : await getAvailableOrders(page, this.data.pageSize)
      const records = (res.records || []).map(o => ({
        ...o,
        orderTime: this.formatTime(o.orderTime)
      }))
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
    if (this.noMore || this.data.loading) return
    this.loadOrders(false)
  },

  async toggleOnline() {
    const newStatus = this.data.onlineStatus ? 0 : 1
    try {
      await updateRiderStatus(newStatus)
      this.setData({ onlineStatus: !this.data.onlineStatus })
      wx.showToast({ title: this.data.onlineStatus ? '已上线' : '已离线', icon: 'success' })
    } catch (e) {
      console.error('切换状态失败', e)
    }
  },

  async onAccept(e) {
    const id = e.currentTarget.dataset.id
    const res = await new Promise(resolve => {
      wx.showModal({
        title: '确认接单',
        content: '确定要接此订单吗？',
        success: resolve
      })
    })
    if (!res.confirm) return

    try {
      if (this.data.tabType === 1) {
        await acceptRefundPickup(id)
        wx.showToast({ title: '已接退款取货单', icon: 'success' })
      } else {
        await acceptOrder(id)
        wx.showToast({ title: '接单成功', icon: 'success' })
      }
      this.loadOrders(true)
      this.loadStat()
    } catch (e) {
      console.error('接单失败', e)
    }
  },

  async viewDetail(e) {
    const order = e.currentTarget.dataset.order
    try {
      const detail = await getOrderDetail(order.id)
      detail.orderTime = this.formatTime(detail.orderTime)
      if (detail.estimatedDeliveryTime) {
        detail.estimatedDeliveryTime = this.formatTime(detail.estimatedDeliveryTime)
      }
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
