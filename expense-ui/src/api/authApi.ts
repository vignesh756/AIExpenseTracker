import { authApi } from './axiosInstance'
import { useAuthStore } from '../store/authStore'

export interface LoginPayload  { email: string; password: string }
export interface RegisterPayload { email: string; password: string }
export interface AuthTokens { accessToken: string }

export const authRequests = {
  login: (payload: LoginPayload) =>
    authApi.post<{ data: AuthTokens }>('/api/v1/auth/login', payload),

  register: (payload: RegisterPayload) =>
    authApi.post<{ data: { userId: string; email: string } }>('/api/v1/auth/register', payload),

  refresh: () =>
    authApi.post<{ data: AuthTokens }>('/api/v1/auth/refresh'),

  logout: () =>
    authApi.post('/api/v1/auth/logout'),

  forgotPassword: (email: string) =>
    authApi.post<{ message: string; resetToken?: string }>('/api/v1/auth/forgot-password', { email }),

  resetPassword: (token: string, newPassword: string) =>
    authApi.post<{ message: string }>('/api/v1/auth/reset-password', { token, newPassword }),

  changePassword: (currentPassword: string, newPassword: string) => {
    const token = useAuthStore.getState().accessToken
    return authApi.post<{ message: string }>(
      '/api/v1/auth/change-password',
      { currentPassword, newPassword },
      { headers: { Authorization: `Bearer ${token}` } },
    )
  },
}
