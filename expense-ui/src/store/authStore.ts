import { create } from 'zustand'

interface AuthStore {
  accessToken: string | null
  userId: string | null
  isAuthenticated: boolean
  isInitializing: boolean
  setAuth: (accessToken: string, userId: string) => void
  clearAuth: () => void
  setInitializing: (val: boolean) => void
}

export const useAuthStore = create<AuthStore>((set) => ({
  accessToken: null,
  userId: null,
  isAuthenticated: false,
  isInitializing: true,

  setAuth: (accessToken, userId) =>
    set({ accessToken, userId, isAuthenticated: true }),

  clearAuth: () =>
    set({ accessToken: null, userId: null, isAuthenticated: false }),

  setInitializing: (val) => set({ isInitializing: val }),
}))
