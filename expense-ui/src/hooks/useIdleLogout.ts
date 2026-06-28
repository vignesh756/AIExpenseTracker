import { useEffect, useRef } from 'react'
import { authRequests } from '../api/authApi'
import { useAuthStore } from '../store/authStore'

const IDLE_MS = 5 * 60 * 1000   // 5 minutes

export function useIdleLogout() {
  const { isAuthenticated, clearAuth } = useAuthStore()
  const timerRef = useRef<ReturnType<typeof setTimeout> | null>(null)

  useEffect(() => {
    if (!isAuthenticated) return

    const reset = () => {
      if (timerRef.current) clearTimeout(timerRef.current)
      timerRef.current = setTimeout(async () => {
        try { await authRequests.logout() } catch { /* best-effort */ }
        clearAuth()
      }, IDLE_MS)
    }

    const events = ['mousedown', 'mousemove', 'keydown', 'scroll', 'touchstart']
    events.forEach((e) => window.addEventListener(e, reset, { passive: true }))
    reset()

    return () => {
      if (timerRef.current) clearTimeout(timerRef.current)
      events.forEach((e) => window.removeEventListener(e, reset))
    }
  }, [isAuthenticated])  // eslint-disable-line react-hooks/exhaustive-deps
}
