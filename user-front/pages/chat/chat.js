const CONFIG = require('../../utils/config')

Page({
  data: {
    messages: [],
    inputValue: '',
    loading: false,
    scrollToId: '',
    sessionId: ''
  },

  onLoad() {
    const app = getApp()
    if (!app.isLoggedIn()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }

    // 会话ID持久化，刷新小程序后可恢复对话上下文
    const userInfo = wx.getStorageSync('userInfo') || {}
    let sessionId = wx.getStorageSync('ai_chat_session_id')
    if (!sessionId) {
      sessionId = 'user_' + (userInfo.id || Date.now()) + '_' + Date.now()
      wx.setStorageSync('ai_chat_session_id', sessionId)
    }
    this.setData({ sessionId })

    // 网络状态检测
    wx.getNetworkType({
      success: (res) => {
        if (res.networkType === 'none') {
          wx.showToast({ title: '当前无网络', icon: 'none' })
        } else if (res.networkType !== 'wifi') {
          wx.showToast({ title: '当前使用移动网络', icon: 'none', duration: 2000 })
        }
      }
    })
    // 监听网络状态变化
    wx.onNetworkStatusChange((res) => {
      if (!res.isConnected) {
        wx.showToast({ title: '网络已断开', icon: 'none' })
      }
    })
  },

  onUnload() {
    // 页面卸载时移除网络监听
    wx.offNetworkStatusChange()
  },

  onInput(e) {
    this.setData({ inputValue: e.detail.value })
  },

  // 快捷操作
  onQuickAction(e) {
    const text = e.currentTarget.dataset.text
    this.setData({ inputValue: text })
    this.onSend()
  },

  // 发送消息
  async onSend() {
    const message = this.data.inputValue.trim()
    if (!message || this.data.loading) return

    const app = getApp()
    const token = app.globalData.token || wx.getStorageSync('token')
    const userInfo = wx.getStorageSync('userInfo') || {}

    // token 为空时提示用户（Agent操作需要token）
    if (!token) {
      wx.showModal({
        title: '提示',
        content: '登录已过期，请重新登录后再使用AI客服功能。',
        confirmText: '去登录',
        showCancel: false,
        success: (res) => {
          if (res.confirm) {
            wx.reLaunch({ url: '/pages/login/login' })
          }
        }
      })
      return  // 不继续发送消息
    }

    // 添加用户消息到列表
    const ts = Date.now()
    const userMsg = {
      id: 'msg_' + ts + '_u',
      role: 'user',
      content: message
    }

    this.setData({
      messages: [...this.data.messages, userMsg],
      inputValue: '',
      loading: true
    })

    this._scrollToBottom()

    try {
      const reply = await this._callAI(message, token, userInfo.id)
      const aiMsg = {
        id: 'msg_' + Date.now() + '_a',
        role: 'ai',
        content: reply
      }
      this.setData({
        messages: [...this.data.messages, aiMsg],
        loading: false
      })
    } catch (err) {
      console.error('AI回复失败', err)
      const errContent = err && err.errMsg && err.errMsg.includes('timeout')
        ? '请求超时，AI客服可能正在处理复杂操作，请稍后再试。'
        : '抱歉，服务暂时繁忙，请稍后再试。'
      const errorMsg = {
        id: 'msg_' + Date.now() + '_e',
        role: 'ai',
        content: errContent
      }
      this.setData({
        messages: [...this.data.messages, errorMsg],
        loading: false
      })
    }

    this._scrollToBottom()
  },

  // 调用AI客服服务
  _callAI(message, token, userId) {
    return new Promise((resolve, reject) => {
      wx.request({
        url: CONFIG.AI_SERVICE_URL + '/api/chat',
        method: 'POST',
        data: {
          user_id: userId || 1,
          session_id: this.data.sessionId,
          message: message,
          source: 'user-front',
          token: token || ''
        },
        header: {
          'Content-Type': 'application/json'
        },
        timeout: 90000,  // Agent可能需要多轮工具调用，设为90秒
        success: (res) => {
          if (res.statusCode === 200 && res.data) {
            resolve(res.data.reply || '抱歉，我没有理解您的问题，请换个方式描述。')
          } else if (res.statusCode === 500) {
            reject(new Error('服务器内部错误'))
          } else {
            reject(new Error(`AI服务异常(${res.statusCode})`))
          }
        },
        fail: (err) => {
          reject(err)
        }
      })
    })
  },

  // 清空对话
  onClearChat() {
    wx.showModal({
      title: '清空对话',
      content: '确定要清空所有对话记录吗？',
      success: (res) => {
        if (res.confirm) {
          // 重置 session_id 开启全新对话
          const userInfo = wx.getStorageSync('userInfo') || {}
          const newSessionId = 'user_' + (userInfo.id || Date.now()) + '_' + Date.now()
          wx.setStorageSync('ai_chat_session_id', newSessionId)
          this.setData({
            messages: [],
            sessionId: newSessionId
          })
        }
      }
    })
  },

  // 滚动到底部
  _scrollToBottom() {
    setTimeout(() => {
      this.setData({ scrollToId: 'scroll-bottom' })
    }, 100)
  }
})
