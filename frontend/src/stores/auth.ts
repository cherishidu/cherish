import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { RoleType } from '@/types'
import { login as loginApi, logout as logoutApi } from '@/api/auth'

export const useAuthStore = defineStore('auth', () => {
  const savedRole = localStorage.getItem('role') as RoleType | null
  const savedToken = localStorage.getItem('token')
  const savedUserId = localStorage.getItem('userId') || ''
  const savedName = localStorage.getItem('userName') || ''

  // 状态
  const isLoggedIn = ref(Boolean(savedToken && savedRole))
  const currentRole = ref<RoleType | null>(savedRole || null)
  const userInfo = ref({
    id: savedUserId,
    name: savedName,
    role: savedRole || null as RoleType | null
  })

  // 登录
  const login = async (role: RoleType, username: string, password: string) => {
    try {
      const response = await loginApi({ role, username, password })

      currentRole.value = response.role
      isLoggedIn.value = true
      userInfo.value = {
        id: String(response.userId),
        name: response.fullName || response.username,
        role: response.role
      }
      localStorage.setItem('token', response.token)
      localStorage.setItem('role', response.role)
      localStorage.setItem('userId', String(response.userId))
      localStorage.setItem('userName', response.fullName || response.username)
    } catch (error) {
      console.error('登录失败:', error)
      throw error
    }
  }

  // 退出登录
  const logout = async () => {
    try {
      await logoutApi()
    } catch (error) {
      console.error('退出失败:', error)
    } finally {
      localStorage.removeItem('token')
      localStorage.removeItem('role')
      localStorage.removeItem('userId')
      localStorage.removeItem('userName')
      isLoggedIn.value = false
      currentRole.value = null
      userInfo.value = {
        id: '',
        name: '',
        role: null
      }
    }
  }

  return {
    isLoggedIn,
    currentRole,
    userInfo,
    login,
    logout
  }
})
