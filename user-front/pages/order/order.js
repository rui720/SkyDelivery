const { getCartList, getDefaultAddress, getAddressList, submitOrder, addAddress, updateAddress, clearCart, getPaymentForm, queryPaymentStatus, getShopStatus, getMyCoupons } = require('../../utils/api')
const CONFIG = require('../../utils/config')

const DELIVERY_FEE = 5.00

Page({
  data: {
    cartList: [],
    defaultAddress: null,
    addressList: [],
    selectedAddressId: null,
    showAddressList: false,
    showAddressForm: false,
    showCouponList: false,
    couponList: [],
    selectedCoupon: null,
    editAddressData: {
      consignee: '',
      phone: '',
      provinceName: '',
      cityName: '',
      districtName: '',
      detail: '',
      isDefault: 1,
      longitude: '',
      latitude: ''
    },
    remark: '',
    payMethod: '1',
    dishTotal: 0,
    deliveryFee: DELIVERY_FEE,
    discount: 0,
    totalPriceStr: '0.00',
    dishTotalStr: '0.00',
    deliveryFeeStr: '5.00',
    discountStr: '0.00',
    statusBarHeight: 0
  },

  onLoad() {
    const app = getApp()
    if (!app.isLoggedIn()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    const sysInfo = wx.getSystemInfoSync()
    this.setData({ statusBarHeight: sysInfo.statusBarHeight || 20 })
    this.loadCartData()
    this.loadDefaultAddress()
  },

  goBack() {
    wx.navigateBack({ delta: 1 })
  },

  async loadCartData() {
    try {
      const data = await getCartList()
      const list = data || []
      let dishTotal = 0
      list.forEach(item => {
        dishTotal += parseFloat(item.amount) * item.number
      })
      const deliveryFee = DELIVERY_FEE
      const total = dishTotal + deliveryFee
      this.setData({
        cartList: list,
        dishTotal: dishTotal,
        deliveryFee: deliveryFee,
        discount: 0,
        selectedCoupon: null,
        totalPriceStr: total.toFixed(2),
        dishTotalStr: dishTotal.toFixed(2),
        deliveryFeeStr: deliveryFee.toFixed(2),
        discountStr: '0.00'
      })
    } catch (e) {
      console.error('加载购物车失败', e)
    }
  },

  calcTotal() {
    const { dishTotal, deliveryFee, selectedCoupon } = this.data
    let discount = 0
    if (selectedCoupon) {
      if (selectedCoupon.type === 0) {
        discount = parseFloat(selectedCoupon.discount)
      } else {
        discount = dishTotal * (1 - parseFloat(selectedCoupon.discount) / 10)
      }
    }
    const total = dishTotal + deliveryFee - discount
    this.setData({
      discount: discount,
      totalPriceStr: Math.max(total, 0).toFixed(2),
      discountStr: discount.toFixed(2)
    })
  },

  async loadDefaultAddress() {
    try {
      const data = await getDefaultAddress()
      if (data) {
        this.setData({
          defaultAddress: data,
          selectedAddressId: data.id
        })
      } else {
        const list = await getAddressList()
        if (list && list.length > 0) {
          this.setData({
            defaultAddress: list[0],
            selectedAddressId: list[0].id
          })
        }
      }
    } catch (e) {
      console.error('加载默认地址失败', e)
    }
  },

  async showAddressPicker() {
    try {
      const data = await getAddressList()
      this.setData({
        addressList: data || [],
        showAddressList: true
      })
    } catch (e) {
      console.error('加载地址列表失败', e)
    }
  },

  hideAddressPicker() {
    this.setData({ showAddressList: false })
  },

  async showCouponPicker() {
    try {
      const data = await getMyCoupons(0)
      // 过滤：菜品总价未达到最低消费门槛的券不可选
      const dishTotal = this.data.dishTotal
      const usable = (data || []).filter(c => {
        if (!c.minAmount || c.minAmount <= 0) return true
        return dishTotal >= c.minAmount
      })
      this.setData({ couponList: usable, showCouponList: true })
    } catch (e) {
      console.error('加载优惠券失败', e)
    }
  },

  hideCouponPicker() {
    this.setData({ showCouponList: false })
  },

  selectCoupon(e) {
    const coupon = e.currentTarget.dataset.coupon
    this.setData({ selectedCoupon: coupon, showCouponList: false })
    this.calcTotal()
  },

  clearCoupon() {
    this.setData({ selectedCoupon: null, showCouponList: false })
    this.calcTotal()
  },

  selectAddress(e) {
    const item = e.currentTarget.dataset.item
    this.setData({
      defaultAddress: item,
      selectedAddressId: item.id,
      showAddressList: false
    })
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
        isDefault: 1,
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
      // 通知组件保存完成（会自动关闭弹窗）
      const form = this.selectComponent('#address-form')
      if (form) form.onSaveDone()
      // 重新加载地址列表
      const addressData = await getAddressList()
      this.setData({ addressList: addressData || [] })
      const selected = (addressData || []).find(a => a.isDefault === 1) || (addressData || [])[0]
      if (selected) {
        this.setData({
          defaultAddress: selected,
          selectedAddressId: selected.id
        })
      }
    } catch (e) {
      console.error('保存地址失败', e)
      const form = this.selectComponent('#address-form')
      if (form) form.onSaveError()
    }
  },

  onRemarkChange(e) {
    this.setData({ remark: e.detail })
  },

  onPayMethodChange(e) {
    this.setData({ payMethod: e.detail })
  },

  async submitOrder() {
    const { cartList, defaultAddress, remark, payMethod } = this.data
    const app = getApp()

    // 再次校验店铺营业状态（防重、防长时间停留后状态变更）
    try {
      const status = await getShopStatus()
      if (status === 0) {
        wx.showToast({ title: '店铺已打烊，暂无法下单', icon: 'none' })
        return
      }
    } catch (e) {
      console.error('校验营业状态失败', e)
    }

    if (!defaultAddress) {
      wx.showModal({
        title: '提示',
        content: '您还没有收货地址，是否现在添加？',
        confirmText: '去添加',
        success: (res) => {
          if (res.confirm) {
            this.addNewAddress()
          }
        }
      })
      return
    }

    if (cartList.length === 0) {
      wx.showToast({ title: '购物车为空', icon: 'none' })
      return
    }

    const items = cartList.map(item => ({
      dishId: item.dishId || null,
      setmealId: item.setmealId || null,
      dishFlavor: item.dishFlavor || '',
      number: item.number,
      amount: item.amount,
      name: item.name || '',
      image: item.image || ''
    }))

    let addressStr = ''
    if (defaultAddress.provinceName) addressStr += defaultAddress.provinceName
    if (defaultAddress.cityName) addressStr += defaultAddress.cityName
    if (defaultAddress.districtName) addressStr += defaultAddress.districtName
    if (defaultAddress.detail) addressStr += defaultAddress.detail

    const totalAmount = parseFloat(this.data.totalPriceStr)
    const orderData = {
      addressBookId: defaultAddress.id,
      payMethod: parseInt(payMethod),
      remark: remark,
      items: items,
      consignee: defaultAddress.consignee || '',
      phone: defaultAddress.phone || '',
      address: addressStr,
      userName: app.globalData.userInfo ? (app.globalData.userInfo.name || '') : '',
      userCouponId: this.data.selectedCoupon ? this.data.selectedCoupon.id : null,
      amount: totalAmount
    }

    try {
      wx.showLoading({ title: '提交中...' })
      const orderId = await submitOrder(orderData)
      await clearCart()
      wx.hideLoading()

      if (CONFIG.SKIP_PAYMENT) {
        wx.showToast({ title: '下单成功（测试模式-免支付）', icon: 'success' })
        setTimeout(() => {
          wx.switchTab({ url: '/pages/orders/orders' })
        }, 1500)
        return
      }

      if (parseInt(payMethod) === 1) {
        await this.handleWechatPay(orderId)
      } else if (parseInt(payMethod) === 2) {
        await this.handleAlipay(orderId)
      } else {
        wx.showToast({ title: '下单成功', icon: 'success' })
        setTimeout(() => {
          wx.switchTab({ url: '/pages/orders/orders' })
        }, 1500)
      }
    } catch (e) {
      wx.hideLoading()
      console.error('提交订单失败', e)
    }
  },

  async handleWechatPay(orderId) {
    try {
      wx.showLoading({ title: '正在调起支付...' })
      const paymentForm = await getPaymentForm(orderId)
      wx.hideLoading()

      if (!paymentForm) {
        wx.showToast({ title: '获取支付参数失败', icon: 'none' })
        return
      }

      const payData = typeof paymentForm === 'string' ? JSON.parse(paymentForm) : paymentForm

      wx.requestPayment({
        timeStamp: payData.timeStamp,
        nonceStr: payData.nonceStr,
        package: payData.package,
        signType: payData.signType || 'MD5',
        paySign: payData.paySign,
        success: () => {
          wx.showToast({ title: '支付成功', icon: 'success' })
          setTimeout(() => {
            wx.switchTab({ url: '/pages/orders/orders' })
          }, 1500)
        },
        fail: (err) => {
          if (err.errMsg && err.errMsg.indexOf('cancel') !== -1) {
            wx.showModal({
              title: '提示',
              content: '支付已取消，请到订单列表中继续支付',
              confirmText: '查看订单',
              success: (res) => {
                if (res.confirm) {
                  wx.switchTab({ url: '/pages/orders/orders' })
                }
              }
            })
          } else {
            wx.showToast({ title: '支付失败', icon: 'none' })
          }
        }
      })
    } catch (e) {
      wx.hideLoading()
      console.error('微信支付调起失败', e)
      wx.showToast({ title: '支付服务异常', icon: 'none' })
    }
  },

  async handleAlipay(orderId) {
    try {
      wx.showLoading({ title: '获取支付信息...' })
      const paymentForm = await getPaymentForm(orderId)
      wx.hideLoading()

      if (!paymentForm) {
        wx.showToast({ title: '获取支付信息失败', icon: 'none' })
        return
      }

      wx.showModal({
        title: '支付宝支付',
        content: '请在浏览器中打开链接完成支付宝支付',
        confirmText: '复制链接',
        cancelText: '稍后支付',
        success: (res) => {
          if (res.confirm) {
            wx.setClipboardData({
              data: paymentForm,
              success: () => {
                wx.showToast({ title: '链接已复制，请在浏览器中打开', icon: 'success' })
              }
            })
          }
          setTimeout(() => {
            wx.switchTab({ url: '/pages/orders/orders' })
          }, 500)
        }
      })
    } catch (e) {
      wx.hideLoading()
      console.error('支付宝支付获取失败', e)
      wx.showToast({ title: '支付服务异常', icon: 'none' })
    }
  }
})
