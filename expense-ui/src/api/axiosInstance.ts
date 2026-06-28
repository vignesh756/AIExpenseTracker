import axios, { AxiosError, InternalAxiosRequestConfig } from 'axios'
import { useAuthStore } from '../store/authStore'

const BASE_URL = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8082'
const AUTH_URL = import.meta.env.VITE_AUTH_BASE_URL ?? 'http://localhost:8081'

export const authApi = axios.create({
  baseURL: AUTH_URL,
  withCredentials: true,   // needed for httpOnly refresh-token cookie
})

export const expenseApi = axios.create({
  baseURL: BASE_URL,
  withCredentials: false,
})

// Attach access token from memory store to every expense-service request
expenseApi.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = useAuthStore.getState().accessToken
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

let isRefreshing = false
let refreshQueue: Array<(token: string) => void> = []

function drainQueue(token: string) {
  refreshQueue.forEach((cb) => cb(token))
  refreshQueue = []
}

// On 401, silently refresh once then replay the failed request
expenseApi.interceptors.response.use(
  (res) => res,
  async (error: AxiosError) => {
    const original = error.config as InternalAxiosRequestConfig & { _retry?: boolean }

    if (error.response?.status === 401 && !original._retry) {
      original._retry = true

      if (isRefreshing) {
        return new Promise<string>((resolve) => {
          refreshQueue.push(resolve)
        }).then((token) => {
          original.headers.Authorization = `Bearer ${token}`
          return expenseApi(original)
        })
      }

      isRefreshing = true
      try {
        const { data } = await authApi.post<{ data: { accessToken: string } }>(
          '/api/v1/auth/refresh',
        )
        const { accessToken } = data.data
        // userId already in store from initial silent refresh
        useAuthStore.getState().setAuth(accessToken, useAuthStore.getState().userId!)
        drainQueue(accessToken)
        original.headers.Authorization = `Bearer ${accessToken}`
        return expenseApi(original)
      } catch {
        useAuthStore.getState().clearAuth()
        return Promise.reject(error)
      } finally {
        isRefreshing = false
      }
    }

    return Promise.reject(error)
  },
)
