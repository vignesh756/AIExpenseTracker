import { z } from 'zod'
import { ALL_CATEGORIES, ALL_PAYMENT_METHODS } from '../types'

export const expenseSchema = z.object({
  shopName: z
    .string()
    .min(1, 'Shop name is required')
    .max(255, 'Shop name must not exceed 255 characters'),

  category: z.enum(ALL_CATEGORIES as [string, ...string[]], {
    errorMap: () => ({ message: 'Please select a category' }),
  }),

  amount: z
    .string()
    .min(1, 'Amount is required')
    .refine((v) => !isNaN(parseFloat(v)) && parseFloat(v) > 0, {
      message: 'Amount must be a positive number',
    })
    .refine((v) => /^\d+(\.\d{1,2})?$/.test(v), {
      message: 'Amount can have at most 2 decimal places',
    }),

  paymentMethod: z.enum(ALL_PAYMENT_METHODS as [string, ...string[]], {
    errorMap: () => ({ message: 'Please select a payment method' }),
  }),

  expenseDate: z
    .string()
    .min(1, 'Date is required')
    .refine((v) => !isNaN(Date.parse(v)), { message: 'Enter a valid date' })
    .refine((v) => new Date(v) <= new Date(), { message: 'Date cannot be in the future' }),

  notes: z.string().max(1000, 'Notes must not exceed 1000 characters').optional(),
})

export type ExpenseFormData = z.infer<typeof expenseSchema>
