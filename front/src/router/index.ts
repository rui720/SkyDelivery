import { createRouter, createWebHistory } from 'vue-router'
import Home from '@/views/Home.vue'
import Dashboard from "@/views/dashboardViews/index.vue";
import Order from "@/views/orderViews/index.vue";
import OrderRecord from "@/views/orderRecordViews/index.vue";
import Statistics from "@/views/statisticsViews/index.vue";
import Dish from "@/views/dishViews/index.vue";
import Setmeal from "@/views/setmealViews/index.vue";
import Category from "@/views/categoryViews/index.vue";
import Employee from "@/views/employeeViews/index.vue";
import Profile from "@/views/profileViews/index.vue";
import Login from "@/views/loginViews/index.vue";
import Review from "@/views/reviewViews/index.vue";
import Rider from "@/views/riderViews/index.vue";
import Notice from "@/views/noticeViews/index.vue";
import Refund from "@/views/refundViews/index.vue";
import Coupon from "@/views/couponViews/index.vue";
import AIAssistant from "@/views/aiViews/index.vue";

const whiteList = ['/login']

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: Login,
      meta: { title: '登录', requiresAuth: false }
    },
    {
      path: '/',
      redirect: '/order'
    },
    {
      path: '/',
      name: 'home',
      component: Home,
      meta: { requiresAuth: true },
      children: [
        {
          path: 'dashboard',
          name: 'dashboard',
          component: Dashboard,
          meta: { title: '数据管理', requiresAuth: true, superAdminOnly: true }
        },
        {
          path: 'order',
          name: 'order',
          component: Order,
          meta: { title: '工作台', requiresAuth: true }
        },
        {
          path: 'order-record',
          name: 'orderRecord',
          component: OrderRecord,
          meta: { title: '订单记录', requiresAuth: true, roles: [0, 1, 2] }
        },
        {
          path: 'statistics',
          name: 'statistics',
          component: Statistics,
          meta: { title: '数据统计', requiresAuth: true, superAdminOnly: true }
        },
        {
          path: 'category',
          name: 'category',
          component: Category,
          meta: { title: '分类管理', requiresAuth: true, roles: [0, 1] }
        },
        {
          path: 'dish',
          name: 'dish',
          component: Dish,
          meta: { title: '菜品管理', requiresAuth: true, roles: [0, 1] }
        },
        {
          path: 'setmeal',
          name: 'setmeal',
          component: Setmeal,
          meta: { title: '套餐管理', requiresAuth: true, roles: [0, 1] }
        },
        {
          path: 'employee',
          name: 'employee',
          component: Employee,
          meta: { title: '员工管理', requiresAuth: true, roles: [0, 1] }
        },
        {
          path: 'review',
          name: 'review',
          component: Review,
          meta: { title: '评价管理', requiresAuth: true, superAdminOnly: true }
        },
        {
          path: 'rider',
          name: 'rider',
          component: Rider,
          meta: { title: '骑手管理', requiresAuth: true, superAdminOnly: true }
        },
        {
          path: 'notice',
          name: 'notice',
          component: Notice,
          meta: { title: '公告管理', requiresAuth: true, superAdminOnly: true }
        },
        {
          path: 'refund',
          name: 'refund',
          component: Refund,
          meta: { title: '退款管理', requiresAuth: true, superAdminOnly: true }
        },
        {
          path: 'profile',
          name: 'profile',
          component: Profile,
          meta: { title: '个人中心', requiresAuth: true }
        },
        {
          path: 'coupon',
          name: 'coupon',
          component: Coupon,
          meta: { title: '优惠券管理', requiresAuth: true, superAdminOnly: true }
        },
        {
          path: 'ai-assistant',
          name: 'aiAssistant',
          component: AIAssistant,
          meta: { title: 'AI助手', requiresAuth: true }
        },
      ]
    },
  ],
})

router.beforeEach((to, _from) => {
  const token = localStorage.getItem('token')
  const userInfoStr = localStorage.getItem('userInfo')

  document.title = to.meta.title ? `${to.meta.title} - 苍穹外卖` : '苍穹外卖'

  if (token && userInfoStr) {
    try {
      const userInfo = JSON.parse(userInfoStr)
      if (userInfo.role === undefined) {
        localStorage.removeItem('token')
        localStorage.removeItem('userInfo')
        return { path: '/login' }
      }
    } catch {
      localStorage.removeItem('token')
      localStorage.removeItem('userInfo')
      return { path: '/login' }
    }
  }

  if (to.meta.requiresAuth !== false && !whiteList.includes(to.path)) {
    if (token) {
      try {
        const userInfo = JSON.parse(localStorage.getItem('userInfo') || '{}')
        // 自定义角色数组限制
        if (to.meta.roles) {
          if (!to.meta.roles.includes(userInfo.role)) {
            return { path: '/order' }
          }
        } else if (to.meta.superAdminOnly) {
          if (userInfo.role !== 0) {
            return { path: '/order' }
          }
        }
      } catch {
        return { path: '/login' }
      }
      return true
    } else {
      return {
        path: '/login',
        query: { redirect: to.fullPath }
      }
    }
  } else {
    if (token && to.path === '/login') {
      return { path: '/' }
    }
    return true
  }
})

export default router
