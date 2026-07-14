const { reportException } = require('../../utils/api')

Page({
  data: {
    orderId: '',
    type: 1,
    description: '',
    images: [],
    submitting: false,
    typeOptions: [
      { value: 1, label: '交通意外' },
      { value: 2, label: '商家出餐慢' },
      { value: 3, label: '客户不在' },
      { value: 4, label: '其他' }
    ]
  },

  onOrderIdInput(e) {
    this.setData({ orderId: e.detail })
  },

  onTypeChange(e) {
    this.setData({ type: Number(e.currentTarget.dataset.value) })
  },

  onDescInput(e) {
    this.setData({ description: e.detail.value })
  },

  chooseImage() {
    const that = this
    wx.chooseImage({
      count: 3 - that.data.images.length,
      sizeType: ['compressed'],
      sourceType: ['album', 'camera'],
      success(res) {
        that.setData({ images: that.data.images.concat(res.tempFilePaths) })
      }
    })
  },

  removeImage(e) {
    const idx = e.currentTarget.dataset.index
    const images = this.data.images
    images.splice(idx, 1)
    this.setData({ images })
  },

  async submitException() {
    if (!this.data.orderId) {
      wx.showToast({ title: '请输入订单ID', icon: 'none' })
      return
    }
    if (!this.data.description.trim()) {
      wx.showToast({ title: '请描述异常情况', icon: 'none' })
      return
    }

    this.setData({ submitting: true })
    try {
      await reportException({
        orderId: Number(this.data.orderId),
        type: this.data.type,
        description: this.data.description,
        images: this.data.images.join(',')
      })
      wx.showToast({ title: '上报成功', icon: 'success' })
      setTimeout(() => wx.navigateBack(), 1500)
    } catch (e) {
      // request module handles error toast automatically
    } finally {
      this.setData({ submitting: false })
    }
  }
})
