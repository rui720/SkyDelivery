const { getReviewList } = require('../../utils/api')

Page({
  data: {
    reviews: [],
    loading: true
  },

  onShow() {
    this.loadReviews()
  },

  onPullDownRefresh() {
    this.loadReviews().then(() => {
      wx.stopPullDownRefresh()
    })
  },

  async loadReviews() {
    const app = getApp()
    if (!app.isLoggedIn()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.setData({ loading: true })
    try {
      const data = await getReviewList()
      this.setData({ reviews: data || [] })
    } catch (err) {
      console.error('加载评价列表失败', err)
    } finally {
      this.setData({ loading: false })
    }
  },

  editReview(e) {
    const { id } = e.currentTarget.dataset
    wx.navigateTo({
      url: '/pages/review/review?reviewId=' + id
    })
  },

  previewImage(e) {
    const { url, urls } = e.currentTarget.dataset
    wx.previewImage({ current: url, urls: urls })
  },

  formatTime(timeStr) {
    if (!timeStr) return ''
    if (typeof timeStr === 'string' && timeStr.includes('T')) {
      return timeStr.replace('T', ' ').substring(0, 16)
    }
    return timeStr
  },

  goBack() {
    wx.navigateBack()
  }
})
