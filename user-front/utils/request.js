const CONFIG = require('./config')

const request = (options) => {
  return new Promise((resolve, reject) => {
    const token = wx.getStorageSync('token')

    const handleUnauthorized = () => {
      wx.removeStorageSync('token')
      wx.removeStorageSync('userInfo')
      try {
        const app = getApp()
        if (app) {
          app.globalData.token = null
          app.globalData.userInfo = null
        }
      } catch (_) {}
      wx.reLaunch({ url: '/pages/login/login' })
    }

    wx.request({
      url: CONFIG.BASE_URL + options.url,
      method: options.method || 'GET',
      data: options.data || {},
      header: {
        'Content-Type': 'application/json',
        'Authorization': token ? 'Bearer ' + token : ''
      },
      success: (res) => {
        if (res.statusCode === 200) {
          if (res.data.code === 200) {
            resolve(res.data.data)
          } else if (res.data.msg === '未登录' || res.data.code === 401) {
            handleUnauthorized()
            reject(res.data)
          } else {
            wx.showToast({
              title: res.data.msg || '请求失败',
              icon: 'none'
            })
            reject(res.data)
          }
        } else if (res.statusCode === 401 || res.statusCode === 403) {
          handleUnauthorized()
          reject(res.data)
        } else {
          wx.showToast({
            title: '网络错误',
            icon: 'none'
          })
          reject(res)
        }
      },
      fail: (err) => {
        wx.showToast({
          title: '网络连接失败',
          icon: 'none'
        })
        reject(err)
      }
    })
  })
}

const get = (url, data) => request({ url, method: 'GET', data })
const post = (url, data) => request({ url, method: 'POST', data })
const put = (url, data) => request({ url, method: 'PUT', data })
const del = (url, data) => request({ url, method: 'DELETE', data })

module.exports = {
  request,
  get,
  post,
  put,
  del
}
