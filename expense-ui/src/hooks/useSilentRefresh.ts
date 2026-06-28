import { useEffect } from 'react'
import { jwtDecode } from 'jwt-decode'
import { authRequests } from '../api/authApi'
import { useAuthStore } from '../store/authStore'

interface JwtPayload { sub: string; exp: number }

export function useSilentRefresh() {
  const { setAuth, clearAuth, setInitializing } = useAuthStore()

  useEffect(() => {
    authRequests
      .refresh()
      .then(({ data }) => {
        const { accessToken } = data.data
        const { sub } = jwtDecode<JwtPayload>(accessToken)
        setAuth(accessToken, sub)
      })
      .catch(() => clearAuth())
      .finally(() => setInitializing(false))
  }, [])  // eslint-disable-line react-hooks/exhaustive-deps
}
