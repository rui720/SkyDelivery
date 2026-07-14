const { getCartList, updateCartItem, removeCartItem, clearCart, getShopStatus } = require('../../utils/api')

Page({
  data: {
    cartList: [],
    totalPrice: 0,
    shopStatus: 1
  },

  onShow() {
    const app = getApp()
    if (!app.isLoggedIn()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.loadShopStatus()
    this.loadCart()
  },

  onPullDownRefresh() {
    this.loadCart().then(() => {
      wx.stopPullDownRefresh()
    })
  },

  async loadShopStatus() {
    try {
      const status = await getShopStatus()
      this.setData({ shopStatus: status })
    } catch (e) {
      console.error('加载营业状态失败', e)
    }
  },

  async loadCart() {
    try {
      const data = await getCartList()
      const list = data || []
      let total = 0
      list.forEach(item => {
        total += parseFloat(item.amount) * item.number
      })
      this.setData({
        cartList: list,
        totalPrice: Math.round(total * 100)
      })
    } catch (e) {
      console.error('加载购物车失败', e)
    }
  },

  async onNumberChange(e) {
    const id = e.currentTarget.dataset.id
    const number = e.detail
    try {
      await updateCartItem({ id, number })
      this.loadCart()
    } catch (e) {
      console.error('更新数量失败', e)
    }
  },

  onSwipeClose(e) {
    const { position, instance } = e.detail
    if (position === 'right') {
      instance.close()
    }
  },

  async deleteItem(e) {
    const id = e.currentTarget.dataset.id
    try {
      await removeCartItem(id)
      wx.showToast({ title: '已删除', icon: 'success' })
      this.loadCart()
    } catch (e) {
      console.error('删除失败', e)
    }
  },

  clearAll() {
    wx.showModal({
      title: '提示',
      content: '确定清空购物车吗？',
      success: async (res) => {
        if (res.confirm) {
          try {
            await clearCart()
            wx.showToast({ title: '已清空', icon: 'success' })
            this.loadCart()
          } catch (e) {
            console.error('清空失败', e)
          }
        }
      }
    })
  },

  onSubmit() {
    if (this.data.shopStatus === 0) {
      wx.showToast({ title: '店铺已打烊，暂无法下单', icon: 'none' })
      return
    }
    wx.navigateTo({ url: '/pages/order/order' })
  },

  goHome() {
    wx.switchTab({ url: '/pages/home/home' })
  }
})