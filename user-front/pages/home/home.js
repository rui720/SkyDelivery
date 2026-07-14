const { getCategoryList, getDishList, getCartList, addToCart, getShopStatus, getSetmealList, getSetmealDetail, addFavorite, removeFavorite, batchCheckFavorite, getNoticeList, getFavoriteDishList, getFavoriteSetmealList } = require('../../utils/api')

Page({
  data: {
    categories: [{ id: 'favorite', name: '我的收藏' }],
    dishes: [],
    setmeals: [],
    filteredDishes: [],
    filteredSetmeals: [],
    currentCategory: '0',
    searchKeyword: '',
    searchHistory: [],
    showSearchHistory: false,
    cartCount: 0,
    shopStatus: 1,
    showDishModal: false,
    currentDish: null,
    selectedFlavorMap: {},
    modalQuantity: 1,
    modalTotalPrice: '0.00',
    showSetmealModal: false,
    currentSetmeal: null,
    pollingTimer: null,
    notices: [],
    showNoticeModal: false,
    currentNotice: null,
    showWelcomeNotice: false,
    welcomeNotices: [],
    swiperCurrent: 0,
    welcomeFromClick: false,
    marqueeText: ''
  },

  onLoad() {
    const app = getApp()
    if (!app.isLoggedIn()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.loadShopStatus()
    this.loadCategories()
    this.loadDishes()
    this.loadSetmeals()
    this.loadCartCount()
    this.loadNotices()
  },

  onShow() {
    this.loadCartCount()
    this.loadFavoriteStatus()
    // 每次页面显示时刷新菜品数据（管理员可能已修改状态）
    this.loadShopStatus()
    this.loadDishes()
    this.loadSetmeals()
    this.loadNotices()
    this.startPolling()
  },

  onHide() {
    this.stopPolling()
  },

  onPullDownRefresh() {
    this.loadShopStatus()
    this.loadCategories()
    this.loadDishes()
    this.loadCartCount()
    wx.stopPullDownRefresh()
  },

  onShopStatusChange(status) {
    this.setData({ shopStatus: status })
  },

  async loadShopStatus() {
    try {
      const status = await getShopStatus()
      this.setData({ shopStatus: status })
    } catch (e) {
      console.error('加载营业状态失败', e)
    }
  },

  // 定时轮询：每 30 秒刷新店铺状态和菜品数据
  startPolling() {
    this.stopPolling()
    const timer = setInterval(() => {
      this.loadShopStatus()
      this.loadDishes()
      this.loadSetmeals()
    }, 30000)
    this.setData({ pollingTimer: timer })
  },

  stopPolling() {
    if (this.data.pollingTimer) {
      clearInterval(this.data.pollingTimer)
      this.setData({ pollingTimer: null })
    }
  },

  // 打烊时阻止页面滚动
  preventMove() {},

  async loadCategories() {
    try {
      const data = await getCategoryList()
      // 在分类列表最前面添加"我的收藏"
      const categories = [{ id: 'favorite', name: '我的收藏' }, ...(data || [])]
      this.setData({ categories })
    } catch (e) {
      console.error('加载分类失败', e)
    }
  },

  async loadDishes() {
    try {
      const data = await getDishList()
      const dishes = data || []
      // 批量查收藏状态，给每道菜打上 isFavorite
      const ids = dishes.map(d => 'dish_' + d.id)
      let favMap = {}
      if (ids.length > 0) {
        try {
          favMap = await batchCheckFavorite(ids.join(','))
        } catch (_) {}
      }
      dishes.forEach(d => { d.isFavorite = favMap['dish_' + d.id] || false })
      this.setData({ dishes })
      this.filterItems()
    } catch (e) {
      console.error('加载菜品失败', e)
    }
  },

  async loadSetmeals() {
    try {
      const data = await getSetmealList()
      const setmeals = (data || []).map(s => ({ ...s, isSetmeal: true }))
      // 批量查收藏状态
      const ids = setmeals.map(s => 'setmeal_' + s.id)
      let favMap = {}
      if (ids.length > 0) {
        try {
          favMap = await batchCheckFavorite(ids.join(','))
        } catch (_) {}
      }
      setmeals.forEach(s => { s.isFavorite = favMap['setmeal_' + s.id] || false })
      this.setData({ setmeals })
      this.filterItems()
    } catch (e) {
      console.error('加载套餐失败', e)
    }
  },

  async loadFavoriteDishes() {
    try {
      const data = await getFavoriteDishList()
      return data || []
    } catch (e) {
      console.error('加载收藏菜品失败', e)
      return []
    }
  },

  async loadFavoriteSetmeals() {
    try {
      const data = await getFavoriteSetmealList()
      return (data || []).map(s => ({ ...s, isSetmeal: true }))
    } catch (e) {
      console.error('加载收藏套餐失败', e)
      return []
    }
  },

  async loadCartCount() {
    try {
      const data = await getCartList()
      let count = 0
      if (data && data.length) {
        data.forEach(item => { count += item.number })
      }
      this.setData({ cartCount: count })
    } catch (e) {
      console.error('加载购物车失败', e)
    }
  },

  async loadNotices() {
    try {
      const data = await getNoticeList()
      const notices = (data || []).filter(n => n.status === 1)
      // 构建跑马灯文字
      const marqueeText = notices.map(n => '【' + (n.type === 0 ? '系统' : '活动') + '】' + n.title).join('  ·  ')
      this.setData({ notices, marqueeText })
      // 首次进入弹出公告（未关闭过）
      this.checkShowWelcomeNotices(notices)
    } catch (e) {
      console.error('加载公告失败', e)
    }
  },

  checkShowWelcomeNotices(notices) {
    if (notices.length === 0) return
    const userInfo = getApp().globalData.userInfo
    const userId = userInfo && userInfo.id
    if (!userId) return
    const dismissed = wx.getStorageSync('notice_dismissed_' + userId)
    if (!dismissed) {
      this.setData({ welcomeNotices: notices, showWelcomeNotice: true, swiperCurrent: 0, welcomeFromClick: false })
    }
  },

  dismissWelcomeNotices() {
    // 仅首次自动弹出时关闭才记录 storage，点击主动查看的不影响
    if (!this.data.welcomeFromClick) {
      const userInfo = getApp().globalData.userInfo
      const userId = userInfo && userInfo.id
      if (userId) {
        wx.setStorageSync('notice_dismissed_' + userId, true)
      }
    }
    this.setData({ showWelcomeNotice: false, welcomeNotices: [], welcomeFromClick: false })
  },

  onSwiperChange(e) {
    this.setData({ swiperCurrent: e.detail.current })
  },

  showMarqueeNotice() {
    const { notices } = this.data
    if (notices.length > 0) {
      this.setData({ welcomeNotices: notices, showWelcomeNotice: true, swiperCurrent: 0, welcomeFromClick: true })
    }
  },

  onNoticeChange(data) {
    this.loadNotices()
    if (data.action === 'CREATE' || data.action === 'STATUS_CHANGE') {
      var title = data.notice ? data.notice.title : ''
      wx.showToast({ title: '新公告：' + title, icon: 'none', duration: 3000 })
    }
  },

  showNoticeDetail(e) {
    const notice = e.currentTarget.dataset.notice
    this.setData({ currentNotice: notice, showNoticeModal: true })
  },

  hideNoticeDetail() {
    this.setData({ showNoticeModal: false, currentNotice: null })
  },

  filterItems() {
    const { dishes, setmeals, currentCategory, searchKeyword } = this.data
    let filteredDishes = dishes
    let filteredSetmeals = setmeals

    if (currentCategory === 'favorite') {
      // 收藏筛选：异步获取收藏数据后赋值
      this.loadFavoriteDishes().then(favDishes => {
        this.setData({ filteredDishes: favDishes })
      })
      this.loadFavoriteSetmeals().then(favSetmeals => {
        this.setData({ filteredSetmeals: favSetmeals })
      })
      return
    }

    if (currentCategory !== '0') {
      filteredDishes = filteredDishes.filter(d => String(d.categoryId) === String(currentCategory))
      filteredSetmeals = filteredSetmeals.filter(s => String(s.categoryId) === String(currentCategory))
    }

    if (searchKeyword) {
      filteredDishes = filteredDishes.filter(d => d.name.indexOf(searchKeyword) !== -1)
      filteredSetmeals = filteredSetmeals.filter(s => s.name.indexOf(searchKeyword) !== -1)
    }

    this.setData({ filteredDishes, filteredSetmeals })
  },

  onCategoryChange(e) {
    this.setData({ currentCategory: e.detail.name }, () => {
      this.filterItems()
    })
  },

  onSearchChange(e) {
    this.setData({ searchKeyword: e.detail })
  },

  onSearch() {
    const keyword = this.data.searchKeyword.trim()
    if (keyword) {
      let history = wx.getStorageSync('searchHistory') || []
      history = history.filter(h => h !== keyword)
      history.unshift(keyword)
      if (history.length > 10) history = history.slice(0, 10)
      wx.setStorageSync('searchHistory', history)
    }
    this.setData({ showSearchHistory: false })
    this.filterItems()
  },

  onSearchCancel() {
    this.setData({ searchKeyword: '', showSearchHistory: false }, () => {
      this.filterItems()
    })
  },

  onSearchFocus() {
    const history = wx.getStorageSync('searchHistory') || []
    this.setData({ searchHistory: history, showSearchHistory: history.length > 0 })
  },

  onHistoryTap(e) {
    const keyword = e.currentTarget.dataset.keyword
    this.setData({ searchKeyword: keyword, showSearchHistory: false }, () => {
      this.filterItems()
    })
  },

  clearSearchHistory() {
    wx.removeStorageSync('searchHistory')
    this.setData({ searchHistory: [], showSearchHistory: false })
  },

  showDishDetail(e) {
    // 打烊时禁止查看详情
    if (this.data.shopStatus === 0) {
      wx.showToast({ title: '店铺已打烊，暂无法点餐', icon: 'none' })
      return
    }
    const item = e.currentTarget.dataset.dish
    if (item.isSetmeal) {
      this.showSetmealDetail(e)
      return
    }
    this.setData({
      showDishModal: true,
      currentDish: item,
      selectedFlavorMap: {},
      modalQuantity: 1,
      modalTotalPrice: item.price
    })
  },

  hideDishDetail() {
    this.setData({ showDishModal: false, currentDish: null })
  },

  selectFlavor(e) {
    const flavor = e.currentTarget.dataset.flavor
    const { selectedFlavorMap } = this.data
    const newMap = { ...selectedFlavorMap }
    if (newMap[flavor]) {
      delete newMap[flavor]
    } else {
      newMap[flavor] = true
    }
    this.setData({ selectedFlavorMap: newMap })
  },

  onModalQuantityChange(e) {
    const qty = e.detail
    const price = this.data.currentDish ? this.data.currentDish.price : 0
    const total = (parseFloat(price) * qty).toFixed(2)
    this.setData({ modalQuantity: qty, modalTotalPrice: total })
  },

  async addToCartFromModal() {
    if (this.data.shopStatus === 0) {
      wx.showToast({ title: '店铺已打烊，暂无法点餐', icon: 'none' })
      return
    }
    const { currentDish, selectedFlavorMap, modalQuantity } = this.data
    if (!currentDish) return

    const selectedFlavors = Object.keys(selectedFlavorMap)
    if (currentDish.flavors && currentDish.flavors.length > 0 && selectedFlavors.length === 0) {
      wx.showToast({ title: '请选择口味', icon: 'none' })
      return
    }

    try {
      await addToCart({
        dishId: currentDish.id,
        dishFlavor: selectedFlavors.join(',') || '',
        number: modalQuantity
      })
      wx.showToast({ title: '已加入购物车', icon: 'success' })
      this.hideDishDetail()
      this.loadCartCount()
    } catch (e) {
      console.error('加入购物车失败', e)
    }
  },

  onAddTap(e) {
    // 打烊时禁止加购
    if (this.data.shopStatus === 0) {
      wx.showToast({ title: '店铺已打烊，暂无法点餐', icon: 'none' })
      return
    }
    const item = e.currentTarget.dataset.dish
    if (item.isSetmeal) {
      this.showSetmealDetail(e)
    } else if (item.flavors && item.flavors.length > 0) {
      this.showDishDetail(e)
    } else {
      this.addToCartDirect(e)
    }
  },

  async addToCartDirect(e) {
    if (this.data.shopStatus === 0) {
      wx.showToast({ title: '店铺已打烊，暂无法点餐', icon: 'none' })
      return
    }
    const item = e.currentTarget.dataset.dish
    try {
      const data = item.isSetmeal ? { setmealId: item.id, number: 1 } : { dishId: item.id, number: 1 }
      await addToCart(data)
      wx.showToast({ title: '已加入购物车', icon: 'success' })
      this.loadCartCount()
    } catch (e) {
      console.error('加入购物车失败', e)
    }
  },

  goToCart() {
    wx.switchTab({ url: '/pages/cart/cart' })
  },

  async showSetmealDetail(e) {
    const item = e.currentTarget.dataset.dish
    try {
      const detail = await getSetmealDetail(item.id)
      this.setData({
        showSetmealModal: true,
        currentSetmeal: detail
      })
    } catch (err) {
      console.error('加载套餐详情失败', err)
    }
  },

  hideSetmealDetail() {
    this.setData({ showSetmealModal: false, currentSetmeal: null })
  },

  async addSetmealToCart() {
    const setmeal = this.data.currentSetmeal
    if (!setmeal) return
    try {
      await addToCart({ setmealId: setmeal.id, number: 1 })
      wx.showToast({ title: '已加入购物车', icon: 'success' })
      this.hideSetmealDetail()
      this.loadCartCount()
    } catch (e) {
      console.error('加入购物车失败', e)
    }
  },

  toggleFavorite(e) {
    const item = e.currentTarget.dataset.dish
    const app = getApp()
    if (!app.isLoggedIn()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }

    const isFav = item.isFavorite
    const request = isFav ? removeFavorite : addFavorite
    const data = item.isSetmeal ? { setmealId: item.id } : { dishId: item.id }

    request(data).then(() => {
      const key = item.isSetmeal ? 'filteredSetmeals' : 'filteredDishes'
      const list = this.data[key].map(d => {
        if (d.id === item.id) d.isFavorite = !isFav
        return d
      })
      this.setData({ [key]: list })
      wx.showToast({ title: isFav ? '已取消收藏' : '已收藏', icon: 'success' })
    }).catch(err => {
      console.error('收藏操作失败', err)
    })
  },

  async loadFavoriteStatus() {
    const app = getApp()
    if (!app.isLoggedIn()) return

    const { filteredDishes, filteredSetmeals } = this.data
    // 不再需要，因为 loadDishes/loadSetmeals 已自带收藏状态
    const ids = []
    filteredDishes.forEach(d => ids.push('dish_' + d.id))
    filteredSetmeals.forEach(s => ids.push('setmeal_' + s.id))

    if (ids.length === 0) return

    try {
      const favMap = await batchCheckFavorite(ids.join(','))
      const newDishes = filteredDishes.map(d => {
        d.isFavorite = favMap['dish_' + d.id] || false
        return d
      })
      const newSetmeals = filteredSetmeals.map(s => {
        s.isFavorite = favMap['setmeal_' + s.id] || false
        return s
      })
      this.setData({ filteredDishes: newDishes, filteredSetmeals: newSetmeals })
    } catch (e) {
      console.error('批量获取收藏状态失败', e)
    }
  }
})