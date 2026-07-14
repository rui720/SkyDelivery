const orderWebSocket = require('./utils/websocket')
const CONFIG = require('./utils/config')
const { autoReceiveCoupons } = require('./utils/api')

App({
  onLaunch() {
    this.silentLogin()
    this._couponChecked = false
  },

  onShow() {
    if (this.globalData.token) {
      this.setupWebSocket()
      if (!this._couponChecked) {
        this._couponChecked = true
        this.autoCheckCoupons()
      }
    }
  },

  onHide() {
  },

  globalData: {
    userInfo: null,
    token: null,
    baseUrl: CONFIG.BASE_URL,
    wsUrl: CONFIG.WS_URL
  },

  silentLogin() {
    const token = wx.getStorageSync('token')
    const userInfo = wx.getStorageSync('userInfo')
    if (token && userInfo) {
      this.globalData.token = token
      this.globalData.userInfo = userInfo
      this.setupWebSocket()
      if (!this._couponChecked) {
        this._couponChecked = true
        this.autoCheckCoupons()
      }
      return
    }

    wx.login({
      success: (res) => {
        if (res.code) {
          wx.request({
            url: CONFIG.BASE_URL + '/api/user/wx/login',
            method: 'POST',
            data: { code: res.code },
            success: (response) => {
              if (response.data && response.data.code === 200 && response.data.data) {
                const data = response.data.data
                this.login(data.token, {
                  id: data.id,
                  name: data.name || '微信用户',
                  openid: data.openid,
                  phone: data.phone || '',
                  avatar: data.avatar || ''
                })
              }
            },
            fail: () => {
              console.log('静默登录失败，用户需手动登录')
            }
          })
        }
      }
    })
  },

  isLoggedIn() {
    return !!this.globalData.token
  },

  login(token, userInfo) {
    this.globalData.token = token
    this.globalData.userInfo = userInfo
    wx.setStorageSync('token', token)
    wx.setStorageSync('userInfo', userInfo)
    this.setupWebSocket()
    this._couponChecked = true
    this.autoCheckCoupons()
  },

  logout() {
    this.globalData.token = null
    this.globalData.userInfo = null
    wx.removeStorageSync('token')
    wx.removeStorageSync('userInfo')
    orderWebSocket.close()
    wx.reLaunch({ url: '/pages/login/login' })
  },

  requireLogin(callback) {
    if (this.isLoggedIn()) {
      callback && callback()
    } else {
      wx.reLaunch({ url: '/pages/login/login' })
    }
  },

  setupWebSocket() {
    orderWebSocket.connect()

    orderWebSocket.addHandler(this.globalMessageHandler)
  },

  globalMessageHandler(data) {
    if (data.type === 'SHOP_STATUS_CHANGE') {
      const status = data.data.status
      const pages = getCurrentPages()
      const currentPage = pages[pages.length - 1]
      if (currentPage && typeof currentPage.onShopStatusChange === 'function') {
        currentPage.onShopStatusChange(status)
      }
      if (status === 0) {
        wx.showToast({ title: '商家已打烊', icon: 'none', duration: 3000 })
      }
    } else if (data.type === 'NOTICE_CHANGE') {
      const pages = getCurrentPages()
      const currentPage = pages[pages.length - 1]
      if (currentPage && typeof currentPage.onNoticeChange === 'function') {
        currentPage.onNoticeChange(data.data)
      }
      if (data.data.action === 'CREATE') {
        wx.showToast({ title: '新公告：' + (data.data.notice.title || ''), icon: 'none', duration: 3000 })
      }
    }
  },

  async autoCheckCoupons() {
    if (!this.globalData.token) return
    try {
      console.log('开始自动检查优惠券...')
      const names = await autoReceiveCoupons()
      console.log('自动领取结果:', names)
      if (names && names.length > 0) {
        const text = '恭喜获得优惠券：' + names.join('、')
        wx.showToast({ title: text, icon: 'none', duration: 3000 })
      }
    } catch (e) {
      console.error('自动领取优惠券失败', e)
    }
  }
})