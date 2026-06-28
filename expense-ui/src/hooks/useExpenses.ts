import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { expenseRequests, type ExpensePayload, type ListParams } from '../api/expenseApi'

export const EXPENSE_KEYS = {
  all: ['expenses'] as const,
  list: (params: ListParams) => ['expenses', 'list', params] as const,
  detail: (id: string) => ['expenses', 'detail', id] as const,
}

export function useExpenseList(params: ListParams) {
  return useQuery({
    queryKey: EXPENSE_KEYS.list(params),
    queryFn: () => expenseRequests.list(params).then((r) => r.data),
  })
}

export function useExpenseDetail(id: string) {
  return useQuery({
    queryKey: EXPENSE_KEYS.detail(id),
    queryFn: () => expenseRequests.getById(id).then((r) => r.data.data),
    enabled: !!id,
  })
}

export function useCreateExpense() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (payload: ExpensePayload) =>
      expenseRequests.create(payload).then((r) => r.data.data),
    onSuccess: () => qc.invalidateQueries({ queryKey: EXPENSE_KEYS.all }),
  })
}

export function useUpdateExpense(id: string) {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (payload: ExpensePayload) =>
      expenseRequests.update(id, payload).then((r) => r.data.data),
    onSuccess: () => qc.invalidateQueries({ queryKey: EXPENSE_KEYS.all }),
  })
}

export function useDeleteExpense() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => expenseRequests.remove(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: EXPENSE_KEYS.all }),
  })
}
