import { Navigate } from 'react-router-dom'
import { useAuthStore } from '../store/authStore'

interface Props { children: React.ReactNode }

export function ProtectedRoute({ children }: Props) {
  const { isAuthenticated, isInitializing } = useAuthStore()

  if (isInitializing) {
    return (
      <div className="min-h-screen flex items-center justify-center">
        <div className="h-8 w-8 animate-spin rounded-full border-4 border-indigo-600 border-t-transparent" />
      </div>
    )
  }

  return isAuthenticated ? <>{children}</> : <Navigate to="/login" replace />
}
