const areaList = require('../../utils/area')
const { findAreaCode } = require('../../utils/areaHelper')

Component({
  properties: {
    // 是否显示
    show: {
      type: Boolean,
      value: false,
      observer: 'onShowChanged'
    },
    // 编辑时传入的地址数据（新增时传空对象或不传）
    addressData: {
      type: Object,
      value: null,
      observer: 'onAddressDataChanged'
    }
  },

  data: {
    formData: {
      consignee: '',
      phone: '',
      provinceName: '',
      cityName: '',
      districtName: '',
      detail: '',
      isDefault: 0,
      longitude: '',
      latitude: ''
    },
    areaText: '',
    areaCode: '',
    showAreaPicker: false,
    areaList: areaList,
    saving: false,
    isEdit: false
  },

  methods: {
    // 初始化表单
    resetForm() {
      this.setData({
        formData: {
          consignee: '',
          phone: '',
          provinceName: '',
          cityName: '',
          districtName: '',
          detail: '',
          isDefault: 0,
          longitude: '',
          latitude: ''
        },
        areaText: '',
        areaCode: '',
        showAreaPicker: false,
        saving: false,
        isEdit: false
      })
    },

    // 加载已有地址数据
    loadAddressData(data) {
      if (!data || !data.id) {
        // 新增模式
        this.setData({
          isEdit: false,
          areaText: '',
          areaCode: ''
        })
        return
      }

      // 编辑模式：加载数据
      const areaText = (data.provinceName || '') + (data.cityName || '') + (data.districtName || '')
      const areaCode = findAreaCode(data.provinceName, data.cityName, data.districtName)

      this.setData({
        formData: {
          consignee: data.consignee || '',
          phone: data.phone || '',
          provinceName: data.provinceName || '',
          cityName: data.cityName || '',
          districtName: data.districtName || '',
          detail: data.detail || '',
          isDefault: data.isDefault || 0,
          longitude: data.longitude || '',
          latitude: data.latitude || ''
        },
        isEdit: true,
        areaText: areaText,
        areaCode: areaCode
      })
    },

    // 监听 show 变化
    onShowChanged(newVal) {
      if (newVal) {
        const addr = this.properties.addressData
        if (addr && addr.id) {
          this.loadAddressData(addr)
        } else if (addr && Object.values(addr).some(v => v !== null && v !== undefined && v !== '')) {
          // 预填模式：父页面传入了一些默认值（如 isDefault: 1）
          this.prefillForm(addr)
        } else {
          this.resetForm()
        }
      }
    },

    // 预填表单（新增地址时从父页面传入默认值）
    prefillForm(addr) {
      this.setData({
        formData: {
          consignee: addr.consignee || '',
          phone: addr.phone || '',
          provinceName: addr.provinceName || '',
          cityName: addr.cityName || '',
          districtName: addr.districtName || '',
          detail: addr.detail || '',
          isDefault: addr.isDefault !== undefined ? addr.isDefault : 0,
          longitude: addr.longitude || '',
          latitude: addr.latitude || ''
        },
        isEdit: false,
        areaText: (addr.provinceName || '') + (addr.cityName || '') + (addr.districtName || ''),
        areaCode: ''
      })
    },

    // 监听 addressData 变化
    onAddressDataChanged(newVal) {
      if (this.properties.show && newVal) {
        if (newVal.id) {
          this.loadAddressData(newVal)
        } else if (Object.values(newVal).some(v => v !== null && v !== undefined && v !== '')) {
          this.prefillForm(newVal)
        } else {
          this.resetForm()
        }
      }
    },

    // 收货人
    onConsigneeChange(e) {
      this.setData({ 'formData.consignee': e.detail })
    },

    // 手机号
    onPhoneChange(e) {
      this.setData({ 'formData.phone': e.detail })
    },

    // 详细地址
    onDetailChange(e) {
      this.setData({ 'formData.detail': e.detail })
    },

    // 默认地址开关
    onDefaultChange(e) {
      this.setData({ 'formData.isDefault': e.detail ? 1 : 0 })
    },

    // 打开省市区选择器
    openAreaPicker() {
      this.setData({ showAreaPicker: true })
    },

    // 关闭省市区选择器
    closeAreaPicker() {
      this.setData({ showAreaPicker: false })
    },

    // 省市区确认
    onAreaConfirm(e) {
      const { values } = e.detail
      const province = values[0] ? values[0].name : ''
      const city = values[1] ? values[1].name : ''
      const district = values[2] ? values[2].name : ''
      this.setData({
        'formData.provinceName': province,
        'formData.cityName': city,
        'formData.districtName': district,
        areaText: province + city + district,
        showAreaPicker: false
      })
    },

    // 定位当前位置
    locateCurrent() {
      wx.showLoading({ title: '定位中...' })
      wx.getLocation({
        type: 'gcj02',
        success: (res) => {
          const lat = res.latitude
          const lng = res.longitude

          this.setData({
            'formData.longitude': lng,
            'formData.latitude': lat
          })

          // 调用后端逆地理编码获取省市区及详细地址
          this.reverseGeocode(lat, lng)
        },
        fail: (err) => {
          wx.hideLoading()
          if (err.errMsg && err.errMsg.indexOf('auth deny') !== -1) {
            wx.showModal({
              title: '定位失败',
              content: '无法获取位置，请检查定位权限是否已开启',
              showCancel: false
            })
          } else if (err.errMsg && err.errMsg.indexOf('cancel') === -1) {
            wx.showToast({ title: '定位失败，请重试', icon: 'none' })
          }
        }
      })
    },

    // 调用后端逆地理编码接口
    reverseGeocode(lat, lng) {
      const token = wx.getStorageSync('token')
      wx.request({
        url: 'http://localhost:8080/api/user/address/geocode',
        method: 'POST',
        data: { latitude: lat, longitude: lng },
        header: {
          'Content-Type': 'application/json',
          'Authorization': token ? 'Bearer ' + token : ''
        },
        success: (res) => {
          if (res.data && res.data.code === 200 && res.data.data) {
            const geo = res.data.data
            const updates = {}
            if (geo.provinceName) {
              updates['formData.provinceName'] = geo.provinceName
            }
            if (geo.cityName) {
              updates['formData.cityName'] = geo.cityName
            }
            if (geo.districtName) {
              updates['formData.districtName'] = geo.districtName
            }
            // 详细地址：用逆地理编码结果中的地址
            if (geo.address) {
              updates['formData.detail'] = geo.address
            }
            if (Object.keys(updates).length > 0) {
              this.setData(updates)
              // 同步更新 areaText
              const fd = this.data.formData
              const text = (geo.provinceName || fd.provinceName || '') + (geo.cityName || fd.cityName || '') + (geo.districtName || fd.districtName || '')
              if (text) {
                this.setData({ areaText: text })
              }
            }
          }
          wx.hideLoading()
          wx.showToast({ title: '定位成功', icon: 'success', duration: 1500 })
        },
        fail: () => {
          wx.hideLoading()
          // 逆地理编码失败，但 GPS 定位成功，提示用户手动填写
          wx.showToast({ title: '定位成功，请手动填写地址', icon: 'none', duration: 2000 })
        }
      })
    },

    // 保存
    onSave() {
      const data = this.data.formData

      if (!data.consignee || !data.consignee.trim()) {
        wx.showToast({ title: '请输入收货人', icon: 'none' })
        return
      }
      if (!data.phone || !/^1[3-9]\d{9}$/.test(data.phone)) {
        wx.showToast({ title: '请输入正确的手机号', icon: 'none' })
        return
      }
      if (!data.provinceName || !data.cityName) {
        wx.showToast({ title: '请选择省市区', icon: 'none' })
        return
      }
      if (!data.detail || !data.detail.trim()) {
        wx.showToast({ title: '请输入详细地址', icon: 'none' })
        return
      }

      this.setData({ saving: true })

      // 触发父组件的保存事件
      this.triggerEvent('save', {
        ...data,
        id: this.data.isEdit ? (this.properties.addressData || {}).id : undefined
      })
    },

    // 父组件调用：保存完成
    onSaveDone() {
      this.setData({ saving: false })
      this.triggerEvent('close')
    },

    // 父组件调用：保存失败
    onSaveError() {
      this.setData({ saving: false })
    }
  }
})
