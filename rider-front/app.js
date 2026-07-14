const riderWebSocket = require('./utils/websocket')
const CONFIG = require('./utils/config')
const { put } = require('./utils/request')

App({
  onLaunch() {
    this.silentLogin()
  },

  onShow() {
    if (this.globalData.token) {
      this.setupWebSocket()
    }
  },

  onHide() {
  },

  globalData: {
    riderInfo: null,
    token: null,
    baseUrl: CONFIG.BASE_URL,
    wsUrl: CONFIG.WS_URL
  },

  silentLogin() {
    const token = wx.getStorageSync('rider_token')
    const riderInfo = wx.getStorageSync('riderInfo')
    if (token && riderInfo) {
      this.globalData.token = token
      this.globalData.riderInfo = riderInfo
      this.setupWebSocket()
      return
    }

    wx.login({
      success: (res) => {
        if (res.code) {
          wx.request({
            url: CONFIG.BASE_URL + '/api/rider/wx/login',
            method: 'POST',
            data: { code: res.code },
            success: (response) => {
              if (response.data && response.data.code === 200 && response.data.data) {
                const data = response.data.data
                this.login(data.token, {
                  id: data.id,
                  name: data.name || '骑手',
                  phone: data.phone || '',
                  avatar: data.avatar || ''
                })
              }
            },
            fail: () => {
              console.log('静默登录失败，骑手需手动登录')
            }
          })
        }
      }
    })
  },

  isLoggedIn() {
    return !!this.globalData.token
  },

  login(token, riderInfo) {
    this.globalData.token = token
    this.globalData.riderInfo = riderInfo
    wx.setStorageSync('rider_token', token)
    wx.setStorageSync('riderInfo', riderInfo)
    this.setupWebSocket()
  },

  logout() {
    this.globalData.token = null
    this.globalData.riderInfo = null
    wx.removeStorageSync('rider_token')
    wx.removeStorageSync('riderInfo')
    this.stopLocationTracking()
    riderWebSocket.close()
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
    riderWebSocket.connect()
    riderWebSocket.addHandler(this.globalMessageHandler)
  },

  globalMessageHandler(data) {
    if (data.type === 'NEW_ORDER' || data.type === 'NEW_ORDER_AVAILABLE') {
      wx.vibrateLong()
      // 页面级 WebSocket 处理函数会显示通知栏，此处不弹窗干扰骑手操作
    } else if (data.type === 'ORDER_STATUS_CHANGE') {
      // 页面级处理函数会显示通知栏
    } else if (data.type === 'ORDER_CANCELLED') {
      // 页面级处理函数会显示通知栏
    } else if (data.type === 'ORDER_TIMEOUT') {
      // 页面级处理函数会显示通知栏
    }
  },

  // 启动位置上报：每2秒获取一次GPS位置并上报到后端（骑手开始配送时调用）
  startLocationTracking() {
    // 先清除已有定时器，避免重复上报
    this.stopLocationTracking()
    this._locationTimer = setInterval(() => {
      wx.getLocation({
        type: 'gcj02',
        success: (res) => {
          if (!this.globalData.token) return
          // 上报骑手位置，请求头会自动带上 JWT token（见 utils/request.js）
          put('/api/rider/location', { lng: res.longitude, lat: res.latitude }).catch(() => {})
        },
        fail: () => {}
      })
    }, CONFIG.LOCATION_REPORT_INTERVAL)
  },

  // 停止位置上报：清除定时器（骑手完成配送时调用）
  stopLocationTracking() {
    if (this._locationTimer) {
      clearInterval(this._locationTimer)
      this._locationTimer = null
    }
  }
})
