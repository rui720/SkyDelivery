const { getRefundOrderList } = require('../../utils/api')

Page({
  data: {
    refundList: [],
    loading: true,
    showDetailModal: false,
    currentOrder: null
  },

  onShow() {
    this.loadRefunds()
  },

  onPullDownRefresh() {
    this.loadRefunds().then(() => {
      wx.stopPullDownRefresh()
    })
  },

  async loadRefunds() {
    const app = getApp()
    if (!app.isLoggedIn()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.setData({ loading: true })
    try {
      const data = await getRefundOrderList(1, 50)
      this.setData({ refundList: data.records || [] })
    } catch (e) {
      console.error('加载退款记录失败', e)
    } finally {
      this.setData({ loading: false })
    }
  },

  showDetail(e) {
    const order = e.currentTarget.dataset.order
    this.setData({ showDetailModal: true, currentOrder: order })
  },

  hideDetail() {
    this.setData({ showDetailModal: false, currentOrder: null })
  },

  formatTime(timeStr) {
    if (!timeStr) return ''
    if (typeof timeStr === 'string' && timeStr.includes('T')) {
      return timeStr.replace('T', ' ').substring(0, 16)
    }
    return timeStr
  }
})
