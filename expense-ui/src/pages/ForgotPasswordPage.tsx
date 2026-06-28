import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Link } from 'react-router-dom'
import { forgotPasswordSchema, type ForgotPasswordFormData } from '../schemas/authSchemas'
import { authRequests } from '../api/authApi'
import { Input } from '../components/ui/Input'
import { Button } from '../components/ui/Button'
import type { AxiosError } from 'axios'
import type { ApiError } from '../types'

export function ForgotPasswordPage() {
  const [serverError, setServerError] = useState<string | null>(null)
  const [resetToken, setResetToken]   = useState<string | null>(null)
  const [submitted, setSubmitted]     = useState(false)

  const { register, handleSubmit, formState: { errors, isSubmitting } } =
    useForm<ForgotPasswordFormData>({ resolver: zodResolver(forgotPasswordSchema) })

  const onSubmit = async (values: ForgotPasswordFormData) => {
    setServerError(null)
    try {
      const { data } = await authRequests.forgotPassword(values.email)
      setResetToken(data.resetToken ?? null)
      setSubmitted(true)
    } catch (err) {
      const axiosErr = err as AxiosError<ApiError>
      setServerError(axiosErr.response?.data?.message ?? 'Something went wrong. Please try again.')
    }
  }

  if (submitted) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-gray-50 px-4">
        <div className="w-full max-w-sm bg-white rounded-2xl shadow-md p-8 text-center">
          <div className="text-4xl mb-4">📧</div>
          <h1 className="text-xl font-bold text-gray-900 mb-2">Check your email</h1>
          <p className="text-sm text-gray-500 mb-4">
            If that email is registered, a reset token has been sent.
          </p>

          {resetToken && (
            <div className="mb-6 rounded-md bg-amber-50 border border-amber-200 p-3 text-left">
              <p className="text-xs font-semibold text-amber-700 mb-1">
                Dev mode — token (would be emailed in production):
              </p>
              <code className="text-xs text-amber-900 break-all">{resetToken}</code>
            </div>
          )}

          <Link
            to="/reset-password"
            className="inline-block w-full text-center bg-indigo-600 text-white rounded-lg py-2 px-4 text-sm font-medium hover:bg-indigo-700 transition-colors"
          >
            Enter reset token
          </Link>
          <p className="mt-4 text-sm text-gray-500">
            <Link to="/login" className="text-indigo-600 hover:underline">Back to sign in</Link>
          </p>
        </div>
      </div>
    )
  }

  return (
    <div className="min-h-screen flex items-center justify-center bg-gray-50 px-4">
      <div className="w-full max-w-sm bg-white rounded-2xl shadow-md p-8">
        <h1 className="text-2xl font-bold text-gray-900 mb-1">Forgot password</h1>
        <p className="text-sm text-gray-500 mb-6">
          Enter your email and we&apos;ll send you a reset token.
        </p>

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
            error={errors.email?.message}
            {...register('email')}
          />
          <Button type="submit" isLoading={isSubmitting} className="w-full mt-2">
            Send reset token
          </Button>
        </form>

        <p className="mt-4 text-center text-sm text-gray-500">
          <Link to="/login" className="text-indigo-600 hover:underline">Back to sign in</Link>
        </p>
      </div>
    </div>
  )
}
