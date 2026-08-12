import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'

// 角色权限配置
const roleRoutes = {
  OWNER: ['stores', 'accounts', 'customers', 'vehicles', 'parts', 'orders', 'inventory-logs', 'finance', 'chat'],
  RECEPTION: ['customers', 'vehicles', 'parts', 'orders', 'chat'],
  TECH: ['parts', 'orders', 'chat'],
  FINANCE: ['parts', 'inventory-logs', 'finance', 'chat']
}

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { requiresAuth: false }
  },
  {
    path: '/',
    component: () => import('@/views/Layout.vue'),
    meta: { requiresAuth: true },
    children: [
      {
        path: '',
        redirect: '/dashboard'
      },
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/Dashboard.vue'),
        meta: { title: '首页' }
      },
      {
        path: 'stores',
        name: 'Stores',
        component: () => import('@/views/Stores.vue'),
        meta: { title: '门店管理' }
      },
      {
        path: 'accounts',
        name: 'Accounts',
        component: () => import('@/views/Accounts.vue'),
        meta: { title: '员工管理' }
      },
      {
        path: 'customers',
        name: 'Customers',
        component: () => import('@/views/Customers.vue'),
        meta: { title: '客户管理' }
      },
      {
        path: 'vehicles',
        name: 'Vehicles',
        component: () => import('@/views/Vehicles.vue'),
        meta: { title: '车辆管理' }
      },
      {
        path: 'parts',
        name: 'Parts',
        component: () => import('@/views/Parts.vue'),
        meta: { title: '配件管理' }
      },
      {
        path: 'orders',
        name: 'Orders',
        component: () => import('@/views/Orders.vue'),
        meta: { title: '维修订单' }
      },
      {
        path: 'inventory-logs',
        name: 'InventoryLogs',
        component: () => import('@/views/InventoryLogs.vue'),
        meta: { title: '库存记录' }
      },
      {
        path: 'finance',
        name: 'Finance',
        component: () => import('@/views/Finance.vue'),
        meta: { title: '财务管理' }
      },
      {
        path: 'chat',
        name: 'ChatAssistant',
        component: () => import('@/views/ChatAssistant.vue'),
        meta: { title: 'AI维修助手' }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const userStore = useUserStore()

  if (to.meta.requiresAuth !== false && !userStore.token) {
    next('/login')
  } else if (to.path === '/login' && userStore.token) {
    next('/')
  } else if (to.path !== '/login' && to.path !== '/dashboard' && userStore.token) {
    // 检查角色权限
    const path = to.path.replace('/', '')
    const allowedRoutes = roleRoutes[userStore.role] || []

    if (!allowedRoutes.includes(path)) {
      ElMessage.error('您没有权限访问此页面')
      next('/dashboard')
    } else {
      next()
    }
  } else {
    next()
  }
})

export default router
