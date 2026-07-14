const { getRiderInfo, getRiderStat, updateRiderStatus, getIncome, updateProfile, withdraw, riderLogout } = require('../../utils/api')

Page({
  data: {
    riderInfo: {},
    stat: {},
    income: {},
    showWithdrawDialog: false,
    showProfileDialog: false,
    withdrawAmount: '',
    editForm: { name: '', phone: '' }
  },

  onLoad() {
    const app = getApp()
    if (!app.isLoggedIn()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.loadInfo()
    this.loadStat()
    this.loadIncome()
  },

  onShow() {
    const app = getApp()
    if (!app.isLoggedIn()) return
    this.loadInfo()
    this.loadStat()
    this.loadIncome()
  },

  onPullDownRefresh() {
    Promise.all([
      this.loadInfo(),
      this.loadStat(),
      this.loadIncome()
    ]).then(() => {
      wx.stopPullDownRefresh()
    })
  },

  async loadInfo() {
    try {
      const riderInfo = await getRiderInfo()
      this.setData({ riderInfo })
    } catch (e) {
      console.error('加载骑手信息失败', e)
    }
  },

  async loadStat() {
    try {
      const stat = await getRiderStat()
      this.setData({ stat })
    } catch (e) {
      console.error('加载统计失败', e)
    }
  },

  async loadIncome() {
    try {
      const income = await getIncome()
      this.setData({ income: income || {} })
    } catch (e) {
      console.error('加载收入失败', e)
    }
  },

  async toggleOnline() {
    const currentStatus = this.data.riderInfo.status
    const newStatus = currentStatus === 0 ? 1 : 0
    try {
      await updateRiderStatus(newStatus)
      wx.showToast({ title: newStatus === 1 ? '已上线' : '已离线', icon: 'success' })
      this.loadInfo()
    } catch (e) {
      console.error('切换状态失败', e)
    }
  },

  showWithdraw() {
    this.setData({ showWithdrawDialog: true, withdrawAmount: '' })
  },

  hideWithdraw() {
    this.setData({ showWithdrawDialog: false })
  },

  onWithdrawAmountChange(e) {
    this.setData({ withdrawAmount: e.detail })
  },

  async confirmWithdraw() {
    const amount = parseFloat(this.data.withdrawAmount)
    if (!amount || amount <= 0) {
      wx.showToast({ title: '请输入有效金额', icon: 'none' })
      return
    }
    try {
      await withdraw(amount)
      wx.showToast({ title: '提现申请已提交', icon: 'success' })
      this.hideWithdraw()
      this.loadIncome()
    } catch (e) {
      console.error('提现失败', e)
    }
  },

  editProfile() {
    this.setData({
      showProfileDialog: true,
      editForm: {
        name: this.data.riderInfo.name || '',
        phone: this.data.riderInfo.phone || ''
      }
    })
  },

  hideProfile() {
    this.setData({ showProfileDialog: false })
  },

  onEditNameChange(e) {
    this.setData({ 'editForm.name': e.detail })
  },

  onEditPhoneChange(e) {
    this.setData({ 'editForm.phone': e.detail })
  },

  async confirmProfile() {
    const { name, phone } = this.data.editForm
    if (!name || !phone) {
      wx.showToast({ title: '请填写完整信息', icon: 'none' })
      return
    }
    try {
      await updateProfile({ name, phone })
      wx.showToast({ title: '更新成功', icon: 'success' })
      this.hideProfile()
      this.loadInfo()
    } catch (e) {
      console.error('更新资料失败', e)
    }
  },

  contactService() {
    wx.makePhoneCall({ phoneNumber: '4001000000' })
  },

  showAbout() {
    wx.showModal({
      title: '关于苍穹配送',
      content: '苍穹配送骑手端 v1.0.0\n为骑手提供便捷的订单管理和配送服务',
      showCancel: false
    })
  },

  onLogout() {
    wx.showModal({
      title: '确认退出',
      content: '确定要退出登录吗？',
      success: async (res) => {
        if (res.confirm) {
          try {
            await riderLogout()
          } catch (e) {
            console.warn('登出请求失败', e)
          }
          const app = getApp()
          app.logout()
        }
      }
    })
  }
})
