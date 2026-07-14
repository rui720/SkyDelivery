<template>
  <div class="home-container">
    <!-- 侧边栏 -->
    <aside class="sidebar" :class="{ collapsed: isCollapsed }">
      <div class="logo-area">
        <img src="" alt="Logo" class="logo-img" />
        <span v-show="!isCollapsed" class="logo-text">苍穹外卖</span>
      </div>

      <nav class="nav-menu">
        <!-- 0. 工作台 - 所有人可见 -->
        <div
            class="menu-item"
            :class="{ active: activeMainMenu === 'order' }"
            @click="handleMainMenuClick('order')"
        >
          <i class="icon-order"></i>
          <span v-show="!isCollapsed" class="menu-text">工作台</span>
        </div>

        <!-- AI助手 - 所有人可见 -->
        <div
            class="menu-item"
            :class="{ active: activeMainMenu === 'ai-assistant' }"
            @click="handleMainMenuClick('ai-assistant')"
        >
          <i class="icon-ai"></i>
          <span v-show="!isCollapsed" class="menu-text">AI助手</span>
        </div>

        <!-- 1. 数据概览（数据管理 + 数据统计）- 仅超级管理员 -->
        <div v-if="userStore.isSuperAdmin" class="menu-group">
          <div
              class="menu-item group-header"
              :class="{ expanded: expandedGroups.overview }"
              @click="toggleGroup('overview')"
          >
            <i class="icon-overview"></i>
            <span v-show="!isCollapsed" class="menu-text">数据概览</span>
            <i v-show="!isCollapsed" class="icon-arrow" :class="{ rotated: expandedGroups.overview }"></i>
          </div>
          <div v-show="expandedGroups.overview && !isCollapsed" class="sub-menu">
            <div
                class="sub-menu-item"
                :class="{ active: activeMainMenu === 'dashboard' }"
                @click="handleMainMenuClick('dashboard')"
            >数据管理</div>
            <div
                class="sub-menu-item"
                :class="{ active: activeMainMenu === 'statistics' }"
                @click="handleMainMenuClick('statistics')"
            >数据统计</div>
          </div>
        </div>

        <!-- 2. 商品与菜单管理（分类 + 菜品 + 套餐）- 管理员及以上 -->
        <div v-if="userStore.role <= 1" class="menu-group">
          <div
              class="menu-item group-header"
              :class="{ expanded: expandedGroups.goods }"
              @click="toggleGroup('goods')"
          >
            <i class="icon-goods"></i>
            <span v-show="!isCollapsed" class="menu-text">商品与菜单</span>
            <i v-show="!isCollapsed" class="icon-arrow" :class="{ rotated: expandedGroups.goods }"></i>
          </div>
          <div v-show="expandedGroups.goods && !isCollapsed" class="sub-menu">
            <div
                class="sub-menu-item"
                :class="{ active: activeMainMenu === 'goods' && activeGoodsSub === 'category' }"
                @click="handleGoodsSubClick('category')"
            >分类管理</div>
            <div
                class="sub-menu-item"
                :class="{ active: activeMainMenu === 'goods' && activeGoodsSub === 'dish' }"
                @click="handleGoodsSubClick('dish')"
            >菜品管理</div>
            <div
                class="sub-menu-item"
                :class="{ active: activeMainMenu === 'goods' && activeGoodsSub === 'setmeal' }"
                @click="handleGoodsSubClick('setmeal')"
            >套餐管理</div>
          </div>
        </div>

        <!-- 3. 订单与售后管理（订单记录 + 退款管理 + 评价管理）-->
        <div class="menu-group">
          <div
              class="menu-item group-header"
              :class="{ expanded: expandedGroups.order }"
              @click="toggleGroup('order')"
          >
            <i class="icon-order-after-sale"></i>
            <span v-show="!isCollapsed" class="menu-text">订单与售后</span>
            <i v-show="!isCollapsed" class="icon-arrow" :class="{ rotated: expandedGroups.order }"></i>
          </div>
          <div v-show="expandedGroups.order && !isCollapsed" class="sub-menu">
            <div
                class="sub-menu-item"
                :class="{ active: activeMainMenu === 'order-record' }"
                @click="handleMainMenuClick('order-record')"
            >订单记录</div>
            <div
                v-if="userStore.isSuperAdmin"
                class="sub-menu-item"
                :class="{ active: activeMainMenu === 'refund' }"
                @click="handleMainMenuClick('refund')"
            >退款管理</div>
            <div
                v-if="userStore.isSuperAdmin"
                class="sub-menu-item"
                :class="{ active: activeMainMenu === 'review' }"
                @click="handleMainMenuClick('review')"
            >评价管理</div>
          </div>
        </div>

        <!-- 4. 人员与配送管理（员工管理 + 骑手管理）-->
        <div class="menu-group">
          <div
              class="menu-item group-header"
              :class="{ expanded: expandedGroups.personnel }"
              @click="toggleGroup('personnel')"
          >
            <i class="icon-personnel"></i>
            <span v-show="!isCollapsed" class="menu-text">人员与配送</span>
            <i v-show="!isCollapsed" class="icon-arrow" :class="{ rotated: expandedGroups.personnel }"></i>
          </div>
          <div v-show="expandedGroups.personnel && !isCollapsed" class="sub-menu">
            <div
                v-if="userStore.role <= 1"
                class="sub-menu-item"
                :class="{ active: activeMainMenu === 'employee' }"
                @click="handleMainMenuClick('employee')"
            >员工管理</div>
            <div
                v-if="userStore.isSuperAdmin"
                class="sub-menu-item"
                :class="{ active: activeMainMenu === 'rider' }"
                @click="handleMainMenuClick('rider')"
            >骑手管理</div>
          </div>
        </div>

        <!-- 5. 运营与营销管理（优惠券 + 公告）-->
        <div v-if="userStore.isSuperAdmin" class="menu-group">
          <div
              class="menu-item group-header"
              :class="{ expanded: expandedGroups.marketing }"
              @click="toggleGroup('marketing')"
          >
            <i class="icon-marketing"></i>
            <span v-show="!isCollapsed" class="menu-text">运营与营销</span>
            <i v-show="!isCollapsed" class="icon-arrow" :class="{ rotated: expandedGroups.marketing }"></i>
          </div>
          <div v-show="expandedGroups.marketing && !isCollapsed" class="sub-menu">
            <div
                class="sub-menu-item"
                :class="{ active: activeMainMenu === 'coupon' }"
                @click="handleMainMenuClick('coupon')"
            >优惠券管理</div>
            <div
                class="sub-menu-item"
                :class="{ active: activeMainMenu === 'notice' }"
                @click="handleMainMenuClick('notice')"
            >公告管理</div>
          </div>
        </div>
      </nav>

      <!-- 折叠按钮 -->
      <div class="collapse-btn" @click="toggleSidebar">
        <i :class="isCollapsed ? 'icon-expand' : 'icon-collapse'"></i>
      </div>
    </aside>

    <!-- 右侧主内容区 -->
    <div class="main-content">
      <header class="header">
        <div class="header-left">
          <i class="menu-toggle" @click="toggleSidebar">☰</i>
        </div>
        <div class="header-right">
          <!-- 店铺营业状态 -->
          <div class="shop-status" @click="toggleShopStatus">
            <span class="status-dot" :class="shopOpen ? 'online' : 'offline'"></span>
            <span class="status-text">{{ shopOpen ? '营业中' : '已打烊' }}</span>
          </div>

          <!--用户头像部分-->
          <el-dropdown @command="handleDropdownCommand" trigger="hover" :hide-on-click="true">
            <div class="user-info">
              <div class="user-avatar-text">{{ avatarText }}</div>
              <span class="user-name">{{ userStore.userName }}</span>
              <i class="icon-dropdown"></i>
            </div>
            <template #dropdown>
              <el-dropdown-menu class="user-dropdown-menu">
                <el-dropdown-item disabled class="dropdown-info-item">
                  <div class="dropdown-user-info">
                    <div class="dropdown-avatar">{{ avatarText }}</div>
                    <div class="dropdown-user-detail">
                      <div class="dropdown-name">{{ userStore.userName }}</div>
                      <div class="dropdown-role">@{{ userStore.userInfo?.username }}</div>
                    </div>
                  </div>
                </el-dropdown-item>
                <el-dropdown-item divided command="profile">
                  <div class="dropdown-action-item">
                    <i class="action-icon">👤</i>
                    <span>个人中心</span>
                  </div>
                </el-dropdown-item>
                <el-dropdown-item command="logout">
                  <div class="dropdown-action-item logout-action">
                    <i class="action-icon">🚪</i>
                    <span>退出登录</span>
                  </div>
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="content-area">
        <router-view></router-view>
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, reactive } from 'vue'
import { useRouter } from "vue-router"
import { ElMessageBox, ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { logoutApi } from '@/api/authApi'
import { getShopStatus, setShopStatus } from '@/api/shopApi'

const router = useRouter()
const userStore = useUserStore()

const isCollapsed = ref(false)

// 展开/折叠状态
const expandedGroups = reactive({
  overview: true,     // 数据概览
  goods: true,        // 商品与菜单
  order: true,        // 订单与售后
  personnel: false,   // 人员与配送
  marketing: false    // 运营与营销
})

const activeMainMenu = ref('order')
const activeGoodsSub = ref<'dish' | 'setmeal' | 'category'>('dish')
const shopOpen = ref(true)

const avatarText = computed(() => {
  const name = userStore.userName
  return name && name !== '未登录' ? name.charAt(0) : '?'
})

const toggleGroup = (group: string) => {
  expandedGroups[group as keyof typeof expandedGroups] = !expandedGroups[group as keyof typeof expandedGroups]
}

const handleMainMenuClick = (menu: string) => {
  activeMainMenu.value = menu
  router.push(menu)
}

const handleGoodsSubClick = (sub: 'dish' | 'setmeal' | 'category') => {
  activeMainMenu.value = 'goods'
  activeGoodsSub.value = sub
  router.push(sub)
}

const toggleSidebar = () => {
  isCollapsed.value = !isCollapsed.value
}

const loadShopStatus = async () => {
  try {
    const res = await getShopStatus()
    if (res.data?.code === 200) {
      shopOpen.value = res.data.data === 1
    }
  } catch (e) {
    console.error(e)
  }
}

const toggleShopStatus = async () => {
  const newStatus = shopOpen.value ? 0 : 1
  try {
    await setShopStatus(newStatus)
    shopOpen.value = !shopOpen.value
    ElMessage.success(shopOpen.value ? '已开始营业' : '已打烊')
  } catch (e) {
    ElMessage.error('状态更新失败')
  }
}

const handleDropdownCommand = async (command: string) => {
  if (command === 'logout') {
    await handleLogout()
  } else if (command === 'profile') {
    router.push('/profile')
  }
}

const handleLogout = async () => {
  try {
    const result = await ElMessageBox.confirm('确定要退出登录吗？', '退出确认', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
      closeOnClickModal: false
    })
    try {
      await logoutApi()
    } catch (error) {
      console.warn('后端退出接口调用失败，继续执行前端退出:', error)
    }
    userStore.logout()
    ElMessage.success('已退出登录')
    window.location.href = '/login'
  } catch (error) {}
}

const handleClickOutside = (e: MouseEvent) => {
  const target = e.target as HTMLElement
  if (target.closest('.user-info') || target.closest('.el-dropdown__popper')) {
    return
  }
}

onMounted(() => {
  document.addEventListener('click', handleClickOutside)
  loadShopStatus()
})

onUnmounted(() => {
  document.removeEventListener('click', handleClickOutside)
})
</script>

<style scoped lang="scss">
.home-container {
  display: flex;
  width: 100%;
  height: 100vh;
  overflow: hidden;
  background: #f0f2f6;
}

/* ========== 侧边栏样式 ========== */
.sidebar {
  width: 240px;
  background: linear-gradient(180deg, #001529 0%, #002140 100%);
  transition: all 0.3s ease;
  overflow-y: auto;
  box-shadow: 2px 0 8px rgba(0, 0, 0, 0.05);
  display: flex;
  flex-direction: column;
  position: relative;

  &::-webkit-scrollbar {
    width: 4px;
  }
  &::-webkit-scrollbar-thumb {
    background: rgba(255, 255, 255, 0.2);
    border-radius: 2px;
  }

  &.collapsed {
    width: 64px;
  }
}

.logo-area {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 64px;
  padding: 0 16px;
  background: rgba(0, 0, 0, 0.2);
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);

  .logo-img {
    width: 32px;
    height: 32px;
    flex-shrink: 0;
  }
  .logo-text {
    margin-left: 12px;
    font-size: 18px;
    font-weight: 600;
    color: #fff;
    white-space: nowrap;
  }
}

.nav-menu {
  flex: 1;
  padding: 16px 0;
}

.menu-item {
  display: flex;
  align-items: center;
  height: 48px;
  padding: 0 16px;
  margin: 4px 8px;
  cursor: pointer;
  border-radius: 8px;
  transition: all 0.2s;
  color: rgba(255, 255, 255, 0.65);

  &:hover {
    background: rgba(255, 255, 255, 0.08);
    color: #fff;
  }
  &.active {
    background: #1890ff;
    color: #fff;

    i {
      color: #fff;
    }
  }

  i {
    width: 24px;
    height: 24px;
    font-size: 20px;
    flex-shrink: 0;
  }

  .menu-text {
    margin-left: 12px;
    font-size: 14px;
    white-space: nowrap;
  }
}

.menu-group {
  .group-header {
    position: relative;

    .icon-arrow {
      margin-left: auto;
      transition: transform 0.2s;
      font-size: 12px;

      &.rotated {
        transform: rotate(180deg);
      }
    }
  }

  .sub-menu {
    padding-left: 32px;

    .sub-menu-item {
      height: 44px;
      line-height: 44px;
      padding: 0 16px;
      margin: 2px 8px;
      border-radius: 8px;
      cursor: pointer;
      font-size: 13px;
      color: rgba(255, 255, 255, 0.65);
      transition: all 0.2s;

      &:hover {
        background: rgba(255, 255, 255, 0.08);
        color: #fff;
      }

      &.active {
        background: #1890ff;
        color: #fff;
      }
    }
  }
}

.collapse-btn {
  position: absolute;
  bottom: 20px;
  left: 50%;
  transform: translateX(-50%);
  width: 32px;
  height: 32px;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s;

  &:hover {
    background: rgba(255, 255, 255, 0.2);
  }

  i {
    color: #fff;
    font-size: 14px;
  }
}

.sidebar.collapsed {
  .menu-text,
  .icon-arrow,
  .sub-menu {
    display: none;
  }

  .menu-item {
    justify-content: center;

    i {
      margin: 0;
    }
  }

  .logo-text {
    display: none;
  }

  .collapse-btn {
    bottom: 20px;
  }
}

/* ========== 右侧主内容 ========== */
.main-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: 64px;
  padding: 0 24px;
  background: #fff;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.05);
  z-index: 10;

  .header-left {
    .menu-toggle {
      font-size: 20px;
      cursor: pointer;
      color: #666;
      transition: color 0.2s;

      &:hover {
        color: #1890ff;
      }
    }
  }

  .header-right {
    display: flex;
    align-items: center;
    gap: 16px;
    position: relative;

    .shop-status {
      display: flex;
      align-items: center;
      gap: 6px;
      padding: 6px 14px;
      border-radius: 20px;
      cursor: pointer;
      transition: all 0.2s;
      user-select: none;
      border: 1px solid #e8e8e8;
      background: #fafafa;

      &:hover {
        background: #f0f0f0;
        border-color: #d9d9d9;
      }

      .status-dot {
        width: 8px;
        height: 8px;
        border-radius: 50%;
        flex-shrink: 0;

        &.online {
          background: #52c41a;
          box-shadow: 0 0 6px rgba(82, 196, 26, 0.5);
        }

        &.offline {
          background: #ff4d4f;
        }
      }

      .status-text {
        font-size: 13px;
        font-weight: 500;
        white-space: nowrap;
      }
    }

    .user-info {
      display: flex;
      align-items: center;
      cursor: pointer;
      padding: 4px 8px;
      border-radius: 8px;
      transition: background 0.2s;

      &:hover {
        background: #f5f7fa;
      }

      .user-avatar-text {
        width: 36px;
        height: 36px;
        border-radius: 50%;
        background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
        color: #fff;
        display: flex;
        align-items: center;
        justify-content: center;
        font-size: 16px;
        font-weight: 600;
        margin-right: 8px;
      }

      .user-name {
        font-size: 14px;
        color: #333;
        margin-right: 8px;
      }

      .icon-dropdown {
        font-size: 12px;
        color: #999;
      }
    }
  }
}

.user-dropdown {
  position: absolute;
  top: 52px;
  right: 0;
  width: 220px;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.12);
  z-index: 100;
  overflow: hidden;

  .dropdown-header {
    display: flex;
    align-items: center;
    padding: 16px;
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);

    .dropdown-avatar {
      width: 40px;
      height: 40px;
      border-radius: 50%;
      background: rgba(255, 255, 255, 0.25);
      color: #fff;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 18px;
      font-weight: 600;
      margin-right: 12px;
      flex-shrink: 0;
    }

    .dropdown-user-detail {
      .dropdown-name {
        color: #fff;
        font-size: 14px;
        font-weight: 600;
      }
      .dropdown-role {
        color: rgba(255, 255, 255, 0.7);
        font-size: 12px;
        margin-top: 2px;
      }
    }
  }

  .dropdown-divider {
    height: 1px;
    background: #ebeef5;
  }

  .dropdown-item {
    display: flex;
    align-items: center;
    padding: 12px 16px;
    cursor: pointer;
    transition: background 0.2s;
    color: #333;
    font-size: 14px;

    &:hover {
      background: #f5f7fa;
      color: #f56c6c;
    }

    i {
      margin-right: 8px;
      font-size: 16px;
    }
  }
}

/* 去掉Element Plus下拉菜单触发器的悬停黑框 */
:deep(.el-dropdown .el-dropdown-selfdefine) {
  outline: none !important;
  border: none !important;
  box-shadow: none !important;
}

:deep(.el-dropdown .el-dropdown-selfdefine:focus) {
  outline: none !important;
  border: none !important;
  box-shadow: none !important;
}

:deep(.el-dropdown .el-dropdown-selfdefine:hover) {
  outline: none !important;
  border: none !important;
  box-shadow: none !important;
  background-color: #f5f7fa !important;
}

/* 优化用户头像区域的样式 */
.header-right .el-dropdown .user-info {
  display: flex;
  align-items: center;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 8px;
  transition: background 0.2s;

  &:hover {
    background: #f5f7fa;
  }

  .user-avatar-text {
    width: 36px;
    height: 36px;
    border-radius: 50%;
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    color: #fff;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 16px;
    font-weight: 600;
    margin-right: 8px;
  }

  .user-name {
    font-size: 14px;
    color: #333;
    margin-right: 8px;
  }

  .icon-dropdown {
    font-size: 12px;
    color: #999;
  }
}

/* Element Plus下拉菜单样式优化 */
:deep(.el-dropdown__popper) {
  border: none !important;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.12) !important;
  border-radius: 12px !important;
  overflow: hidden !important;
  padding: 0 !important;
  min-width: 200px !important;

  .el-popper__arrow::before {
    border: none !important;
    box-shadow: none !important;
  }

  .el-dropdown-menu {
    border: none !important;
    padding: 0 !important;
    border-radius: 12px !important;
    overflow: hidden !important;

    .el-dropdown-menu__item {
      padding: 0 !important;
      line-height: normal !important;
      height: auto !important;
      border-radius: 0 !important;

      &.is-disabled {
        opacity: 1 !important;
        cursor: default !important;

        &:hover {
          background-color: transparent !important;
        }
      }

      &:not(.is-disabled):hover {
        background-color: #f5f7fa !important;
      }
    }
  }
}

.dropdown-user-info {
  display: flex;
  align-items: center;
  padding: 16px 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);

  .dropdown-avatar {
    width: 44px;
    height: 44px;
    border-radius: 50%;
    background: rgba(255, 255, 255, 0.25);
    color: #fff;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 20px;
    font-weight: 600;
    margin-right: 12px;
    flex-shrink: 0;
  }

  .dropdown-user-detail {
    .dropdown-name {
      color: #fff;
      font-size: 15px;
      font-weight: 600;
    }
    .dropdown-role {
      color: rgba(255, 255, 255, 0.7);
      font-size: 12px;
      margin-top: 4px;
    }
  }
}

.dropdown-action-item {
  display: flex;
  align-items: center;
  padding: 12px 20px;
  font-size: 14px;
  color: #333;
  width: 100%;
  box-sizing: border-box;

  .action-icon {
    margin-right: 10px;
    font-size: 16px;
    font-style: normal;
  }

  span {
    flex: 1;
  }
}

.logout-action {
  color: #f56c6c;
}

.content-area {
  flex: 1;
  padding: 20px;
  overflow-y: auto;

  &::-webkit-scrollbar {
    width: 6px;
    height: 6px;
  }

  &::-webkit-scrollbar-thumb {
    background: #d9d9d9;
    border-radius: 3px;

    &:hover {
      background: #bfbfbf;
    }
  }
}

.icon-overview {
  &::before { content: "📊"; }
}
.icon-order {
  &::before { content: "📋"; }
}
.icon-ai {
  &::before { content: "🤖"; }
}
.icon-order-after-sale {
  &::before { content: "🛒"; }
}
.icon-goods {
  &::before { content: "🍽️"; }
}
.icon-personnel {
  &::before { content: "👥"; }
}
.icon-marketing {
  &::before { content: "📢"; }
}
.icon-collapse {
  &::before { content: "◀"; }
}
.icon-expand {
  &::before { content: "▶"; }
}
.icon-dropdown {
  &::before { content: "▼"; }
}
.icon-arrow {
  &::before { content: "▼"; }
}
.icon-logout {
  &::before { content: "🚪"; }
}
.menu-toggle {
  &::before { content: "☰"; }
}

@media (max-width: 768px) {
  .sidebar {
    position: fixed;
    left: 0;
    top: 0;
    bottom: 0;
    z-index: 100;
    transform: translateX(0);
    transition: transform 0.3s;

    &.collapsed {
      transform: translateX(-100%);
    }
  }

  .main-content {
    width: 100%;
  }
}
</style>
