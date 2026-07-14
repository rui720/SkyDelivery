const { getMyCoupons, receiveCoupon } = require('../../utils/api')

Page({
  data: {
    tabs: ['可使用', '已使用', '已过期'],
    activeTab: 0,
    coupons: [],
    loading: true
  },

  onShow() {
    this.loadCoupons()
  },

  onPullDownRefresh() {
    this.loadCoupons().then(() => {
      wx.stopPullDownRefresh()
    })
  },

  onTabChange(e) {
    this.setData({ activeTab: e.currentTarget.dataset.index })
    this.loadCoupons()
  },

  async loadCoupons() {
    const app = getApp()
    if (!app.isLoggedIn()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.setData({ loading: true })
    try {
      const statusMap = { 0: 0, 1: 1, 2: 2 }
      const data = await getMyCoupons(statusMap[this.data.activeTab])
      this.setData({ coupons: data || [] })
    } catch (err) {
      console.error('加载优惠券失败', err)
    } finally {
      this.setData({ loading: false })
    }
  },

  async onReceiveCoupon(e) {
    const couponId = e.currentTarget.dataset.id
    try {
      await receiveCoupon(couponId)
      wx.showToast({ title: '领取成功', icon: 'success' })
      this.loadCoupons()
    } catch (err) {
      console.error('领取优惠券失败', err)
    }
  },

  goBack() {
    wx.navigateBack()
  }
})
