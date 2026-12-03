import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/Register.vue'),
    meta: { title: '注册' }
  },
  {
    path: '/',
    name: 'Layout',
    component: () => import('@/views/Layout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/Dashboard.vue'),
        meta: { title: '工作台', requiresAuth: true, roles: ['STUDENT', 'WORKER', 'ADMIN'] }
      },
      {
        path: 'order-submit',
        name: 'OrderSubmit',
        component: () => import('@/views/OrderSubmit.vue'),
        meta: { title: '提交报修', requiresAuth: true, roles: ['STUDENT'] }
      },
      {
        path: 'my-orders',
        name: 'MyOrders',
        component: () => import('@/views/MyOrders.vue'),
        meta: { title: '我的工单', requiresAuth: true, roles: ['STUDENT', 'ADMIN'] }
      },
      {
        path: 'order-detail/:id',
        name: 'OrderDetail',
        component: () => import('@/views/OrderDetail.vue'),
        meta: { title: '工单详情', requiresAuth: true, roles: ['STUDENT', 'WORKER', 'ADMIN'] }
      },
      {
        path: 'worker-orders',
        name: 'WorkerOrders',
        component: () => import('@/views/WorkerOrders.vue'),
        meta: { title: '维修接单', requiresAuth: true, roles: ['WORKER'] }
      },
      {
        path: 'admin-users',
        name: 'AdminUsers',
        component: () => import('@/views/AdminUsers.vue'),
        meta: { title: '用户管理', requiresAuth: true, roles: ['ADMIN'] }
      },
      {
        path: 'building-manage',
        name: 'BuildingManage',
        component: () => import('@/views/BuildingManage.vue'),
        meta: { title: '楼栋管理', requiresAuth: true, roles: ['ADMIN'] }
      },
      {
        path: 'statistics',
        name: 'Statistics',
        component: () => import('@/views/Statistics.vue'),
        meta: { title: '统计分析', requiresAuth: true, roles: ['ADMIN'] }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/Profile.vue'),
        meta: { title: '个人中心', requiresAuth: true, roles: ['STUDENT', 'WORKER', 'ADMIN'] }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫 — 未登录重定向到 /login，已登录按角色校验访问权限
router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')
  if (to.meta.requiresAuth && !token) {
    next('/login')
    return
  }

  // 已登录时解析用户角色，默认为学生
  if (token) {
    let role = 'STUDENT'
    try {
      const userInfo = JSON.parse(localStorage.getItem('userInfo') || '{}')
      role = userInfo.role || 'STUDENT'
    } catch (e) {
      role = 'STUDENT'
    }

    const allowedRoles = to.meta.roles
    if (allowedRoles && !allowedRoles.includes(role)) {
      ElMessage.warning('无权限访问该页面')
      // 已在工作台时不再重复跳转，避免死循环
      if (to.path !== '/dashboard') {
        next('/dashboard')
      } else {
        next(false)
      }
      return
    }
  }

  document.title = to.meta.title ? `高校报修系统 - ${to.meta.title}` : '高校后勤报修系统'
  next()
})

export default router
