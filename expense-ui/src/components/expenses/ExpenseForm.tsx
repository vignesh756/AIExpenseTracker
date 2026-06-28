import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { expenseSchema, type ExpenseFormData } from '../../schemas/expenseSchema'
import { Input } from '../ui/Input'
import { Select } from '../ui/Select'
import { Button } from '../ui/Button'
import type { Expense, Category, PaymentMethod } from '../../types'
import { ALL_CATEGORIES, ALL_PAYMENT_METHODS, CATEGORY_LABELS, PAYMENT_METHOD_LABELS } from '../../types'

interface ExpenseFormProps {
  initial?: Expense
  onSubmit: (data: ExpenseFormData) => Promise<void>
  isSubmitting: boolean
}

export function ExpenseForm({ initial, onSubmit, isSubmitting }: ExpenseFormProps) {
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<ExpenseFormData>({
    resolver: zodResolver(expenseSchema),
    defaultValues: initial
      ? {
          shopName: initial.shopName,
          category: initial.category,
          amount: String(initial.amount),
          paymentMethod: initial.paymentMethod,
          expenseDate: initial.expenseDate,
          notes: initial.notes ?? '',
        }
      : { expenseDate: new Date().toISOString().split('T')[0] },
  })

  return (
    <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
      <Input
        label="Shop / Merchant Name"
        placeholder="e.g. Dmart, Zomato"
        error={errors.shopName?.message}
        {...register('shopName')}
      />

      <Select
        label="Category"
        placeholder="Select category"
        options={ALL_CATEGORIES.map((c) => ({ value: c, label: CATEGORY_LABELS[c as Category] }))}
        error={errors.category?.message}
        {...register('category')}
      />

      <Input
        label="Amount (INR)"
        type="text"
        inputMode="decimal"
        placeholder="0.00"
        error={errors.amount?.message}
        {...register('amount')}
      />

      <Select
        label="Payment Method"
        placeholder="Select payment method"
        options={ALL_PAYMENT_METHODS.map((m) => ({ value: m, label: PAYMENT_METHOD_LABELS[m as PaymentMethod] }))}
        error={errors.paymentMethod?.message}
        {...register('paymentMethod')}
      />

      <Input
        label="Date"
        type="date"
        error={errors.expenseDate?.message}
        {...register('expenseDate')}
      />

      <div className="flex flex-col gap-1">
        <label className="text-sm font-medium text-gray-700">Notes (optional)</label>
        <textarea
          className="rounded-md border border-gray-300 px-3 py-2 text-sm shadow-sm focus:outline-none focus:ring-2 focus:ring-indigo-500 resize-none"
          rows={3}
          placeholder="Any additional notes..."
          {...register('notes')}
        />
        {errors.notes && <p className="text-xs text-red-600">{errors.notes.message}</p>}
      </div>

      <Button type="submit" isLoading={isSubmitting} className="w-full">
        {initial ? 'Update Expense' : 'Add Expense'}
      </Button>
    </form>
  )
}
