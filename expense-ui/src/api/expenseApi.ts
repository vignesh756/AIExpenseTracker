import { expenseApi } from './axiosInstance'
import type { Expense, PagedResponse, Category, PaymentMethod } from '../types'

export interface ExpensePayload {
  shopName: string
  category: Category
  amount: string
  paymentMethod: PaymentMethod
  expenseDate: string
  notes?: string
}

export interface ListParams {
  category?: Category
  paymentMethod?: PaymentMethod
  from?: string
  to?: string
  page?: number
  size?: number
}

export const expenseRequests = {
  list: (params: ListParams) =>
    expenseApi.get<PagedResponse<Expense>>('/api/v1/expenses', { params }),

  getById: (id: string) =>
    expenseApi.get<{ data: Expense }>(`/api/v1/expenses/${id}`),

  create: (payload: ExpensePayload) =>
    expenseApi.post<{ data: Expense }>('/api/v1/expenses', payload),

  update: (id: string, payload: ExpensePayload) =>
    expenseApi.put<{ data: Expense }>(`/api/v1/expenses/${id}`, payload),

  remove: (id: string) =>
    expenseApi.delete(`/api/v1/expenses/${id}`),
}
