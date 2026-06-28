import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Link, useNavigate } from 'react-router-dom'
import { jwtDecode } from 'jwt-decode'
import { loginSchema, type LoginFormData } from '../schemas/authSchemas'
import { authRequests } from '../api/authApi'
import { useAuthStore } from '../store/authStore'
import { Input } from '../components/ui/Input'
import { Button } from '../components/ui/Button'
import type { AxiosError } from 'axios'
import type { ApiError } from '../types'

export function LoginPage() {
  const navigate = useNavigate()
  const { setAuth } = useAuthStore()
  const [serverError, setServerError] = useState<string | null>(null)

  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm<LoginFormData>({
    resolver: zodResolver(loginSchema),
  })

  const onSubmit = async (values: LoginFormData) => {
    setServerError(null)
    try {
      const { data } = await authRequests.login(values)
      const { accessToken } = data.data
      const { sub } = jwtDecode<{ sub: string }>(accessToken)
      setAuth(accessToken, sub)
      navigate('/expenses')
    } catch (err) {
      const axiosErr = err as AxiosError<ApiError>
      setServerError(axiosErr.response?.data?.message ?? 'Login failed. Please try again.')
    }
  }

  return (
    <div className="relative min-h-screen flex items-center justify-center bg-gradient-to-br from-indigo-900 via-indigo-800 to-purple-900 px-4 overflow-hidden">
      {/* Decorative money/finance symbols */}
      <span className="select-none pointer-events-none absolute top-6 left-8 text-6xl text-white opacity-10">₹</span>
      <span className="select-none pointer-events-none absolute top-12 left-1/3 text-5xl text-white opacity-15">$</span>
      <span className="select-none pointer-events-none absolute top-4 right-16 text-7xl text-white opacity-10">€</span>
      <span className="select-none pointer-events-none absolute top-1/4 left-6 text-4xl text-white opacity-20">£</span>
      <span className="select-none pointer-events-none absolute top-1/3 right-8 text-8xl text-white opacity-10">¥</span>
      <span className="select-none pointer-events-none absolute top-1/2 left-12 text-5xl text-white opacity-15">₿</span>
      <span className="select-none pointer-events-none absolute top-2/3 left-1/4 text-6xl text-white opacity-10">$</span>
      <span className="select-none pointer-events-none absolute top-3/4 right-1/4 text-4xl text-white opacity-20">₹</span>
      <span className="select-none pointer-events-none absolute bottom-16 left-16 text-7xl text-white opacity-10">€</span>
      <span className="select-none pointer-events-none absolute bottom-8 right-12 text-5xl text-white opacity-15">₿</span>
      <span className="select-none pointer-events-none absolute bottom-1/3 right-6 text-6xl text-white opacity-10">£</span>
      <span className="select-none pointer-events-none absolute top-16 left-2/3 text-4xl text-white opacity-20">¥</span>
      <span className="select-none pointer-events-none absolute bottom-1/4 left-1/2 text-5xl text-white opacity-10">$</span>
      <span className="select-none pointer-events-none absolute top-1/2 right-1/3 text-7xl text-white opacity-15">₹</span>

      <div className="relative z-10 w-full max-w-sm bg-white rounded-2xl shadow-md p-8">
        <h1 className="text-2xl font-bold text-gray-900 mb-1">Sign in</h1>
        <p className="text-sm text-gray-500 mb-6">AI Expense Tracker</p>

        {serverError && (
          <div className="mb-4 rounded-md bg-red-50 border border-red-200 p-3 text-sm text-red-700">
            {serverError}
          </div>
        )}

        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          <Input
            label="Email"
            type="email"
            autoComplete="email"
            placeholder="you@example.com"
            error={errors.email?.message}
            {...register('email')}
          />
          <Input
            label="Password"
            type="password"
            autoComplete="current-password"
            placeholder="••••••••"
            error={errors.password?.message}
            {...register('password')}
          />
          <div className="flex justify-end">
            <Link to="/forgot-password" className="text-sm text-indigo-600 hover:underline">
              Forgot password?
            </Link>
          </div>
          <Button type="submit" isLoading={isSubmitting} className="w-full mt-2">
            Sign in
          </Button>
        </form>

        <p className="mt-4 text-center text-sm text-gray-500">
          Don&apos;t have an account?{' '}
          <Link to="/register" className="text-indigo-600 hover:underline font-medium">
            Sign up
          </Link>
        </p>
      </div>
    </div>
  )

}
