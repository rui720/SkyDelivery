Component({
  properties: {
    text: {
      type: String,
      value: ''
    },
    duration: {
      type: Number,
      value: 5000
    }
  },

  data: {
    visible: false,
    animData: {},
    startX: 0,
    startY: 0
  },

  methods: {
    show(text) {
      const t = text || this.properties.text
      if (!t) return

      this.setData({ text: t, visible: true })

      if (this._hideTimer) {
        clearTimeout(this._hideTimer)
      }

      this._hideTimer = setTimeout(() => {
        this.hide()
      }, this.properties.duration)
    },

    hide() {
      this.setData({ visible: false })
      if (this._hideTimer) {
        clearTimeout(this._hideTimer)
        this._hideTimer = null
      }
    },

    onTouchStart(e) {
      const touch = e.touches[0]
      this.setData({
        startX: touch.clientX,
        startY: touch.clientY
      })
    },

    onTouchMove(e) {
      const touch = e.touches[0]
      const deltaX = touch.clientX - this.data.startX
      const deltaY = touch.clientY - this.data.startY

      // 左滑或上滑
      if (deltaX < -30 || deltaY < -30) {
        this.hide()
      }
    },

    onTouchEnd(e) {
      const touch = e.changedTouches[0]
      const deltaX = touch.clientX - this.data.startX
      const deltaY = touch.clientY - this.data.startY

      // 左滑或上滑距离足够则关闭
      if (deltaX < -50 || deltaY < -50) {
        this.hide()
      }
    }
  }
})