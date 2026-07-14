const { wxLogin, phoneLogin, sendSmsCode } = require('../../utils/api')

const app = getApp()

Page({
  data: {
    loading: false,
    agreed: false,
    showPhoneDialog: false,
    phone: '',
    smsCode: '',
    canSendCode: true,
    codeText: '获取验证码',
    phoneLoading: false
  },

  onLoad() {
    if (app.isLoggedIn()) {
      wx.switchTab({ url: '/pages/home/home' })
    }
  },

  onToggleAgree() {
    this.setData({ agreed: !this.data.agreed })
  },

  onShowUserAgreement() {
    wx.showModal({
      title: '用户协议',
      content: '欢迎使用苍穹外卖小程序。请仔细阅读以下条款：\n1. 用户应提供真实、准确的个人信息。\n2. 用户应妥善保管账号和密码。\n3. 禁止将账号转让或出售给他人。\n4. 用户应遵守相关法律法规。',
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

  onWxLogin() {
    if (!this.data.agreed) {
      wx.showToast({ title: '请先同意用户协议和隐私政策', icon: 'none' })
      return
    }

    this.setData({ loading: true })

    wx.login({
      success: (loginRes) => {
        if (loginRes.code) {
          this.doWxLogin(loginRes.code)
        } else {
          this.setData({ loading: false })
          wx.showToast({ title: '微信登录失败', icon: 'none' })
        }
      },
      fail: () => {
        this.setData({ loading: false })
        wx.showToast({ title: '微信登录失败', icon: 'none' })
      }
    })
  },

  async doWxLogin(code) {
    try {
      const data = await wxLogin(code)
      if (data && data.token) {
        app.login(data.token, {
          id: data.id,
          name: data.name || '微信用户',
          openid: data.openid,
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
      console.error('微信登录失败:', e)
      wx.showToast({ title: '登录失败，请重试', icon: 'none' })
    } finally {
      this.setData({ loading: false })
    }
  },

  onPhoneLogin() {
    if (!this.data.agreed) {
      wx.showToast({ title: '请先同意用户协议和隐私政策', icon: 'none' })
      return
    }
    this.setData({ showPhoneDialog: true })
  },

  onClosePhoneDialog() {
    this.setData({ showPhoneDialog: false })
  },

  onPhoneInput(e) {
    this.setData({ phone: e.detail.value })
  },

  onSmsCodeInput(e) {
    this.setData({ smsCode: e.detail.value })
  },

  async onSendSmsCode() {
    const { phone, canSendCode } = this.data
    if (!canSendCode) return
    if (!phone) {
      wx.showToast({ title: '请输入手机号', icon: 'none' })
      return
    }
    if (!/^1[3-9]\d{9}$/.test(phone)) {
      wx.showToast({ title: '手机号格式错误', icon: 'none' })
      return
    }

    this.startCountdown()

    try {
      await sendSmsCode(phone)
      wx.showToast({ title: '验证码已发送', icon: 'success' })
    } catch (err) {
      console.error('发送验证码失败:', err)
    }
  },

  startCountdown() {
    this.setData({ canSendCode: false, codeText: '60s' })
    let count = 60
    const timer = setInterval(() => {
      count--
      if (count <= 0) {
        clearInterval(timer)
        this.setData({ canSendCode: true, codeText: '获取验证码' })
      } else {
        this.setData({ codeText: count + 's' })
      }
    }, 1000)
  },

  async onConfirmPhoneLogin() {
    const { phone, smsCode } = this.data
    if (!phone) {
      wx.showToast({ title: '请输入手机号', icon: 'none' })
      return
    }
    if (!/^1[3-9]\d{9}$/.test(phone)) {
      wx.showToast({ title: '手机号格式错误', icon: 'none' })
      return
    }
    if (!smsCode) {
      wx.showToast({ title: '请输入验证码', icon: 'none' })
      return
    }

    this.setData({ phoneLoading: true })

    try {
      const data = await phoneLogin(phone, smsCode)
      if (data && data.token) {
        app.login(data.token, {
          id: data.id,
          name: data.name || '用户',
          openid: data.openid,
          phone: data.phone || phone,
          avatar: data.avatar || ''
        })
        this.setData({ showPhoneDialog: false })
        wx.showToast({ title: '登录成功', icon: 'success' })
        setTimeout(() => {
          wx.switchTab({ url: '/pages/home/home' })
        }, 800)
      } else {
        wx.showToast({ title: '登录返回数据异常', icon: 'none' })
      }
    } catch (e) {
      console.error('手机号登录失败:', e)
      wx.showToast({ title: '登录失败，请重试', icon: 'none' })
    } finally {
      this.setData({ phoneLoading: false })
    }
  }
})