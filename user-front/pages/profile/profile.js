const { getUserInfo, getAddressList, addAddress, updateAddress, deleteAddress } = require('../../utils/api')

Page({
  data: {
    userInfo: {},
    addressList: [],
    showAddressForm: false,
    editAddressData: {
      consignee: '',
      phone: '',
      provinceName: '',
      cityName: '',
      districtName: '',
      detail: '',
      isDefault: 0,
      longitude: '',
      latitude: ''
    }
  },

  onShow() {
    const app = getApp()
    if (!app.isLoggedIn()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.loadUserInfo()
    this.loadAddressList()
  },

  onPullDownRefresh() {
    Promise.all([
      this.loadUserInfo(),
      this.loadAddressList()
    ]).then(() => {
      wx.stopPullDownRefresh()
    })
  },

  async loadUserInfo() {
    try {
      const data = await getUserInfo()
      if (data) {
        this.setData({ userInfo: data })
        wx.setStorageSync('userInfo', data)
        const app = getApp()
        app.globalData.userInfo = data
      }
    } catch (e) {
      console.error('加载用户信息失败', e)
      // API 返回未登录或 token 过期时，request.js 已自动清缓存并跳转登录页
      // 如果没跳转（如网络不通），则手动处理
      if (e && (e.code === 401 || (e.msg && e.msg.indexOf('未登录') !== -1))) {
        const app = getApp()
        app.globalData.token = null
        app.globalData.userInfo = null
        wx.reLaunch({ url: '/pages/login/login' })
      }
    }
  },

  async loadAddressList() {
    try {
      const data = await getAddressList()
      this.setData({ addressList: data || [] })
    } catch (e) {
      console.error('加载地址列表失败', e)
    }
  },

  goAddress() {
    if (this.data.addressList.length === 0) {
      this.addNewAddress()
    } else {
      wx.pageScrollTo({ selector: '.address-section', duration: 300 })
    }
  },

  showAbout() {
    wx.showModal({
      title: '关于我们',
      content: '苍穹外卖 - 美食即刻送达',
      showCancel: false
    })
  },

  goToAIChat() {
    wx.navigateTo({ url: '/pages/chat/chat' })
  },

  contactService() {
    wx.makePhoneCall({ phoneNumber: '400-888-8888' })
  },

  addNewAddress() {
    this.setData({
      showAddressForm: true,
      editAddressData: {
        consignee: '',
        phone: '',
        provinceName: '',
        cityName: '',
        districtName: '',
        detail: '',
        isDefault: 0,
        longitude: '',
        latitude: ''
      }
    })
  },

  editAddress(e) {
    const item = e.currentTarget.dataset.item
    this.setData({
      showAddressForm: true,
      editAddressData: { ...item }
    })
  },

  hideAddressForm() {
    this.setData({ showAddressForm: false })
  },

  // 地址表单保存回调
  async onAddressSave(e) {
    const data = e.detail
    try {
      if (data.id) {
        await updateAddress(data)
      } else {
        await addAddress(data)
      }
      wx.showToast({ title: '保存成功', icon: 'success' })
      const form = this.selectComponent('#address-form')
      if (form) form.onSaveDone()
      this.loadAddressList()
    } catch (e) {
      console.error('保存地址失败', e)
      const form = this.selectComponent('#address-form')
      if (form) form.onSaveError()
    }
  },

  deleteAddress(e) {
    const id = e.currentTarget.dataset.id
    wx.showModal({
      title: '提示',
      content: '确定删除该地址吗？',
      success: async (res) => {
        if (res.confirm) {
          try {
            await deleteAddress(id)
            wx.showToast({ title: '已删除', icon: 'success' })
            this.loadAddressList()
          } catch (e) {
            console.error('删除地址失败', e)
          }
        }
      }
    })
  },

  onLogout() {
    wx.showModal({
      title: '提示',
      content: '确定退出登录吗？',
      success: (res) => {
        if (res.confirm) {
          const app = getApp()
          app.logout()
        }
      }
    })
  },

  goToFavorites() {
    wx.switchTab({ url: '/pages/home/home' })
  },

  goToRefunds() {
    wx.navigateTo({ url: '/pages/refunds/refunds' })
  }
})
