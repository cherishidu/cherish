import request from '@/services/http'
import type { LoginRequest, LoginResponse } from '@/types'

/**
 * 用户登录接口
 * @param data 登录请求数据
 */
export const login = (data: LoginRequest): Promise<LoginResponse> => {
  return request.post('/auth/login', data)
}

/**
 * 用户退出接口
 */
export const logout = (): Promise<void> => {
  return request.post('/auth/logout')
}

/**
 * 刷新token接口
 */
export const refreshToken = (): Promise<LoginResponse> => {
  return request.post('/auth/refresh-token')
}

/**
 * 获取用户信息
 */
export const getUserInfo = () => {
  return request.get('/auth/user-info')
}
