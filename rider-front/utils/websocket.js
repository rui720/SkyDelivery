const CONFIG = require('./config')

class RiderWebSocket {
  constructor() {
    this.socketTask = null
    this.handlers = []
    this.reconnectCount = 0
    this.maxReconnect = CONFIG.WS_RECONNECT_MAX
    this.reconnectInterval = CONFIG.WS_RECONNECT_INTERVAL
    this.isConnecting = false
    this.shouldReconnect = true
  }

  connect() {
    if (this.socketTask || this.isConnecting) return

    const token = wx.getStorageSync('rider_token')
    if (!token) return

    this.isConnecting = true
    const wsUrl = CONFIG.WS_URL + '/ws/rider?token=' + token

    try {
      this.socketTask = wx.connectSocket({ url: wsUrl, success: () => {} })

      wx.onSocketOpen(() => {
        console.log('骑手WebSocket已连接')
        this.isConnecting = false
        this.reconnectCount = 0
      })

      wx.onSocketMessage((res) => {
        try {
          const data = JSON.parse(res.data)
          this.handlers.forEach(handler => {
            if (typeof handler === 'function') {
              handler(data)
            }
          })
        } catch (e) {
          console.error('WebSocket消息解析失败', e)
        }
      })

      wx.onSocketError(() => {
        console.log('骑手WebSocket连接错误')
        this.socketTask = null
        this.isConnecting = false
        this.tryReconnect()
      })

      wx.onSocketClose(() => {
        console.log('骑手WebSocket已关闭')
        this.socketTask = null
        this.isConnecting = false
        if (this.shouldReconnect) {
          this.tryReconnect()
        }
      })
    } catch (e) {
      console.error('WebSocket连接失败', e)
      this.isConnecting = false
      this.tryReconnect()
    }
  }

  tryReconnect() {
    if (this.reconnectCount >= this.maxReconnect) {
      console.log('WebSocket重连次数已达上限')
      return
    }
    this.reconnectCount++
    console.log(`WebSocket尝试重连(${this.reconnectCount}/${this.maxReconnect})`)
    setTimeout(() => {
      this.connect()
    }, this.reconnectInterval)
  }

  addHandler(handler) {
    if (typeof handler === 'function' && !this.handlers.includes(handler)) {
      this.handlers.push(handler)
    }
  }

  removeHandler(handler) {
    this.handlers = this.handlers.filter(h => h !== handler)
  }

  close() {
    this.shouldReconnect = false
    if (this.socketTask) {
      wx.closeSocket()
      this.socketTask = null
    }
    this.handlers = []
    this.reconnectCount = 0
  }

  reconnect() {
    this.close()
    this.shouldReconnect = true
    this.connect()
  }
}

const riderWebSocket = new RiderWebSocket()

module.exports = riderWebSocket
