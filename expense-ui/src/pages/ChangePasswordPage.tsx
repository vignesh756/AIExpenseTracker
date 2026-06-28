import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Link } from 'react-router-dom'
import { changePasswordSchema, type ChangePasswordFormData } from '../schemas/authSchemas'
import { authRequests } from '../api/authApi'
import { Input } from '../components/ui/Input'
import { Button } from '../components/ui/Button'
import type { AxiosError } from 'axios'
import type { ApiError } from '../types'

export function ChangePasswordPage() {
  const [serverError, setServerError] = useState<string | null>(null)
  const [success, setSuccess] = useState(false)

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
    reset,
  } = useForm<ChangePasswordFormData>({
    resolver: zodResolver(changePasswordSchema),
  })

  const onSubmit = async (values: ChangePasswordFormData) => {
    setServerError(null)
    try {
      await authRequests.changePassword(values.currentPassword, values.newPassword)
      setSuccess(true)
      reset()
    } catch (err) {
      const axiosErr = err as AxiosError<ApiError>
      const status = axiosErr.response?.status
      const code = axiosErr.response?.data?.code

      if (status === 401 && code === 'INVALID_CURRENT_PASSWORD') {
        setServerError('Current password is incorrect')
      } else if (status === 422 && code === 'SAME_PASSWORD') {
        setServerError('New password must be different from your current password')
      } else {
        setServerError(axiosErr.response?.data?.message ?? 'Failed to change password. Please try again.')
      }
    }
  }

  return (
    <div className="min-h-screen flex items-center justify-center bg-gray-50 px-4">
      <div className="w-full max-w-sm bg-white rounded-2xl shadow-md p-8">
        <h1 className="text-2xl font-bold text-gray-900 mb-1">Change password</h1>
        <p className="text-sm text-gray-500 mb-6">AI Expense Tracker</p>

        {serverError && (
          <div className="mb-4 rounded-md bg-red-50 border border-red-200 p-3 text-sm text-red-700">
            {serverError}
          </div>
        )}

        {success ? (
          <div className="space-y-4">
            <div className="rounded-md bg-green-50 border border-green-200 p-3 text-sm text-green-700">
              Password changed successfully.
            </div>
            <Link
              to="/expenses"
              className="block text-center text-sm text-indigo-600 hover:underline font-medium"
            >
              Back to expenses
            </Link>
          </div>
        ) : (
          <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
            <Input
              label="Current Password"
              type="password"
              autoComplete="current-password"
              placeholder="••••••••"
              error={errors.currentPassword?.message}
              {...register('currentPassword')}
            />
            <Input
              label="New Password"
              type="password"
              autoComplete="new-password"
              placeholder="••••••••"
              error={errors.newPassword?.message}
              {...register('newPassword')}
            />
            <Input
              label="Confirm New Password"
              type="password"
              autoComplete="new-password"
              placeholder="••••••••"
              error={errors.confirmPassword?.message}
              {...register('confirmPassword')}
            />
            <Button type="submit" isLoading={isSubmitting} className="w-full mt-2">
              Change password
            </Button>
          </form>
        )}

        <p className="mt-6 text-center text-sm">
          <Link to="/expenses" className="text-indigo-600 hover:underline">
            ← Back to expenses
          </Link>
        </p>
      </div>
    </div>
  )
}
