const { riderLogin } = require('../../utils/api')

const app = getApp()

Page({
  data: {
    loading: false,
    agreed: false,
    username: '',
    password: ''
  },

  onLoad() {
    if (app.isLoggedIn()) {
      wx.switchTab({ url: '/pages/home/home' })
    }
  },

  onUsernameInput(e) {
    this.setData({ username: e.detail.value })
  },

  onPasswordInput(e) {
    this.setData({ password: e.detail.value })
  },

  onToggleAgree() {
    this.setData({ agreed: !this.data.agreed })
  },

  onShowUserAgreement() {
    wx.showModal({
      title: '用户协议',
      content: '欢迎使用苍穹配送骑手端。请仔细阅读以下条款：\n1. 骑手应提供真实、准确的个人信息。\n2. 骑手应遵守平台配送规范。\n3. 禁止将账号转让或出售给他人。\n4. 骑手应遵守相关法律法规。',
      showCancel: false
    })
  },

  onShowPrivacyPolicy() {
    wx.showModal({
      title: '隐私政策',
      content: '我们重视您的隐私保护：\n1. 我们仅收集必要的信息以提供服务。\n2. 未经您的同意，我们不会向第三方共享您的个人信息。\n3. 我们采取合理措施保护您的信息安全。',
      showCancel: false
    })
  },

  async onLogin() {
    if (!this.data.agreed) {
      wx.showToast({ title: '请先同意用户协议和隐私政策', icon: 'none' })
      return
    }

    const { username, password } = this.data
    if (!username) {
      wx.showToast({ title: '请输入用户名', icon: 'none' })
      return
    }
    if (!password) {
      wx.showToast({ title: '请输入密码', icon: 'none' })
      return
    }

    this.setData({ loading: true })

    try {
      const data = await riderLogin(username, password)
      if (data && data.token) {
        app.login(data.token, {
          id: data.id,
          username: data.username || '',
          name: data.name || '骑手',
          phone: data.phone || '',
          avatar: data.avatar || ''
        })
        wx.showToast({ title: '登录成功', icon: 'success' })
        setTimeout(() => {
          wx.switchTab({ url: '/pages/home/home' })
        }, 800)
      } else {
        wx.showToast({ title: '登录返回数据异常', icon: 'none' })
      }
    } catch (e) {
      console.error('登录失败:', e)
      wx.showToast({ title: e?.response?.data?.message || '登录失败，请重试', icon: 'none' })
    } finally {
      this.setData({ loading: false })
    }
  }
})