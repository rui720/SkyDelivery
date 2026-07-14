const { submitReview, updateReview, uploadImage, getReviewDetail } = require('../../utils/api')

Page({
  data: {
    orderId: null,
    dishId: null,
    reviewId: null,
    rating: 5,
    content: '',
    images: [],
    submitting: false,
    isEdit: false,
    loading: false
  },

  onLoad(options) {
    // 编辑模式：有 reviewId 则从 API 加载已有数据
    if (options.reviewId) {
      wx.setNavigationBarTitle({ title: '修改评价' })
      this.setData({ reviewId: parseInt(options.reviewId), isEdit: true, loading: true })
      this.loadReviewDetail(parseInt(options.reviewId))
    } else {
      this.setData({
        orderId: options.orderId || null,
        dishId: options.dishId || null
      })
    }
  },

  async loadReviewDetail(reviewId) {
    try {
      const data = await getReviewDetail(reviewId)
      this.setData({
        rating: data.rating || 5,
        content: data.content || '',
        images: data.images ? data.images.split(',').filter(Boolean) : [],
        loading: false
      })
    } catch (err) {
      console.error('加载评价详情失败', err)
      wx.showToast({ title: '加载失败', icon: 'none' })
      setTimeout(() => { wx.navigateBack() }, 1000)
    }
  },

  onRatingChange(e) {
    const index = e.currentTarget.dataset.index
    this.setData({ rating: index + 1 })
  },

  onContentInput(e) {
    this.setData({ content: e.detail.value })
  },

  chooseImage() {
    const that = this
    wx.chooseMedia({
      count: 3 - that.data.images.length,
      mediaType: ['image'],
      sourceType: ['album', 'camera'],
      success(res) {
        const newImages = res.tempFiles.map(f => f.tempFilePath)
        that.setData({
          images: that.data.images.concat(newImages)
        })
      }
    })
  },

  removeImage(e) {
    const idx = e.currentTarget.dataset.index
    const images = this.data.images
    images.splice(idx, 1)
    this.setData({ images })
  },

  async submitReview() {
    if (this.data.submitting) return
    if (!this.data.content.trim()) {
      wx.showToast({ title: '请输入评价内容', icon: 'none' })
      return
    }

    this.setData({ submitting: true })
    try {
      // 区分已有 OSS 图片和新上传的临时文件
      const existingUrls = []
      const newTempFiles = []
      for (const img of this.data.images) {
        if (img.startsWith('http://tmp/') || img.startsWith('wxfile://') || img.startsWith('https://tmp/')) {
          newTempFiles.push(img)
        } else {
          existingUrls.push(img)
        }
      }

      let newUrls = []
      if (newTempFiles.length > 0) {
        wx.showLoading({ title: '上传图片中...' })
        const uploadPromises = newTempFiles.map(img => uploadImage(img))
        newUrls = await Promise.all(uploadPromises)
        wx.hideLoading()
      }

      const allImages = [...existingUrls, ...newUrls]

      if (this.data.isEdit) {
        await updateReview({
          reviewId: this.data.reviewId,
          rating: this.data.rating,
          content: this.data.content,
          images: allImages.join(',')
        })
        wx.showToast({ title: '修改成功', icon: 'success' })
      } else {
        await submitReview({
          orderId: this.data.orderId,
          dishId: this.data.dishId,
          rating: this.data.rating,
          content: this.data.content,
          images: allImages.join(',')
        })
        wx.showToast({ title: '评价成功', icon: 'success' })
      }
      setTimeout(() => { wx.navigateBack() }, 1500)
    } catch (err) {
      wx.hideLoading()
      console.error('评价失败', err)
      wx.showToast({ title: '操作失败，请重试', icon: 'none' })
    } finally {
      this.setData({ submitting: false })
    }
  }
})