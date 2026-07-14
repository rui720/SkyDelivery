const CONFIG = require('./config')

class OrderWebSocket {
  constructor() {
    this.socketTask = null
    this.reconnectTimer = null
    this.reconnectCount = 0
    this.maxReconnectCount = CONFIG.WS_RECONNECT_MAX
    this.reconnectInterval = CONFIG.WS_RECONNECT_INTERVAL
    this.isManualClose = false
    this.handlers = []
  }

  connect() {
    if (this.socketTask && this.socketTask.readyState === 1) return

    this.isManualClose = false

    const token = wx.getStorageSync('token')
    if (!token) return

    const url = CONFIG.WS_URL + '/ws/order?channel=user&token=' + token

    this.socketTask = wx.connectSocket({
      url: url,
      complete: () => {}
    })

    this.socketTask.onOpen(() => {
      console.log('用户端WebSocket连接成功')
      this.reconnectCount = 0
    })

    this.socketTask.onMessage((res) => {
      try {
        const data = JSON.parse(res.data)
        this.handlers.forEach(handler => {
          try {
            handler(data)
          } catch (e) {
            console.error('WebSocket处理器执行失败', e)
          }
        })
      } catch (e) {
        console.error('解析WebSocket消息失败', e)
      }
    })

    this.socketTask.onClose(() => {
      console.log('用户端WebSocket连接关闭')
      this.socketTask = null
      if (!this.isManualClose) {
        this.reconnect()
      }
    })

    this.socketTask.onError((err) => {
      console.error('用户端WebSocket错误', err)
    })
  }

  addHandler(handler) {
    if (typeof handler === 'function' && !this.handlers.includes(handler)) {
      this.handlers.push(handler)
    }
  }

  removeHandler(handler) {
    this.handlers = this.handlers.filter(h => h !== handler)
  }

  reconnect() {
    if (this.reconnectCount >= this.maxReconnectCount) {
      console.log('WebSocket重连次数已达上限')
      return
    }
    this.reconnectCount++
    console.log('WebSocket尝试重连(' + this.reconnectCount + '/' + this.maxReconnectCount + ')')
    this.reconnectTimer = setTimeout(() => {
      this.connect()
    }, this.reconnectInterval)
  }

  close() {
    this.isManualClose = true
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer)
      this.reconnectTimer = null
    }
    if (this.socketTask) {
      this.socketTask.close({})
      this.socketTask = null
    }
    this.handlers = []
  }

  isConnected() {
    return this.socketTask && this.socketTask.readyState === 1
  }
}

const orderWebSocket = new OrderWebSocket()

module.exports = orderWebSocket
