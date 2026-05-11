import { createRouter, createWebHistory, RouteRecordRaw } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

// 定义路由
const routes: RouteRecordRaw[] = [
  {
    path: '/',
    redirect: '/login'
  },
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { requiresAuth: false }
  },
  {
    path: '/student',
    name: 'StudentDashboard',
    component: () => import('@/views/StudentDashboard.vue'),
    meta: { requiresAuth: true, roles: ['student'] }
  },
  {
    path: '/parent',
    name: 'ParentDashboard',
    component: () => import('@/views/ParentDashboard.vue'),
    meta: { requiresAuth: true, roles: ['parent'] }
  },
  {
    path: '/teacher',
    name: 'TeacherDashboard',
    component: () => import('@/views/TeacherDashboard.vue'),
    meta: { requiresAuth: true, roles: ['teacher'] }
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/NotFound.vue')
  }
]

// 创建路由实例
const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes
})

// 路由守卫
router.beforeEach((to, _from, next) => {
  const authStore = useAuthStore()
  const meta = (to.meta ?? {}) as { requiresAuth?: boolean; roles?: string[] }
  const requiredRoles = Array.isArray(meta.roles) ? meta.roles : []

  // 检查是否需要认证
  if (meta.requiresAuth === true) {
    if (!authStore.isLoggedIn) {
      next('/login')
    } else if (requiredRoles.length > 0 && (!authStore.currentRole || !requiredRoles.includes(authStore.currentRole))) {
      next('/login')
    } else {
      next()
    }
  } else {
    next()
  }
})

export default router
