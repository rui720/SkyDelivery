const { getFavoriteList, removeFavorite } = require('../../utils/api')

Page({
  data: {
    favorites: [],
    loading: true
  },

  onShow() {
    this.loadFavorites()
  },

  onPullDownRefresh() {
    this.loadFavorites().then(() => {
      wx.stopPullDownRefresh()
    })
  },

  async loadFavorites() {
    const app = getApp()
    if (!app.isLoggedIn()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.setData({ loading: true })
    try {
      const data = await getFavoriteList()
      this.setData({ favorites: data || [] })
    } catch (err) {
      console.error('加载收藏列表失败', err)
    } finally {
      this.setData({ loading: false })
    }
  },

  async removeFav(e) {
    const { dishid, setmealid } = e.currentTarget.dataset
    try {
      const data = {}
      if (dishid) data.dishId = dishid
      if (setmealid) data.setmealId = setmealid
      await removeFavorite(data)
      wx.showToast({ title: '已取消收藏', icon: 'success' })
      this.loadFavorites()
    } catch (err) {
      console.error('取消收藏失败', err)
    }
  },

  goBack() {
    wx.navigateBack()
  }
})
