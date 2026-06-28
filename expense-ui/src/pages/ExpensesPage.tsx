import { useState } from 'react'
import { useNavigate, Link } from 'react-router-dom'
import { authRequests } from '../api/authApi'
import { useAuthStore } from '../store/authStore'
import { useExpenseList, useDeleteExpense, useCreateExpense, useUpdateExpense } from '../hooks/useExpenses'
import { ExpenseCard } from '../components/expenses/ExpenseCard'
import { ExpenseForm } from '../components/expenses/ExpenseForm'
import { Button } from '../components/ui/Button'
import { Select } from '../components/ui/Select'
import { Input } from '../components/ui/Input'
import type { Expense, Category, PaymentMethod } from '../types'
import { ALL_CATEGORIES, ALL_PAYMENT_METHODS, CATEGORY_LABELS, PAYMENT_METHOD_LABELS } from '../types'
import type { ExpenseFormData } from '../schemas/expenseSchema'

type Mode = 'list' | 'create' | 'edit'

export function ExpensesPage() {
  const navigate = useNavigate()
  const { clearAuth } = useAuthStore()

  const [mode, setMode] = useState<Mode>('list')
  const [editingExpense, setEditingExpense] = useState<Expense | null>(null)
  const [deletingId, setDeletingId] = useState<string | null>(null)

  const [filterCategory, setFilterCategory] = useState<Category | ''>('')
  const [filterPayment, setFilterPayment] = useState<PaymentMethod | ''>('')
  const [filterFrom, setFilterFrom] = useState('')
  const [filterTo, setFilterTo] = useState('')
  const [page, setPage] = useState(0)

  const params = {
    category: filterCategory || undefined,
    paymentMethod: filterPayment || undefined,
    from: filterFrom || undefined,
    to: filterTo || undefined,
    page,
    size: 20,
  }

  const { data, isLoading, isError } = useExpenseList(params)
  const createMutation = useCreateExpense()
  const updateMutation = useUpdateExpense(editingExpense?.expenseId ?? '')
  const deleteMutation = useDeleteExpense()

  const handleLogout = async () => {
    try { await authRequests.logout() } catch { /* best-effort */ }
    clearAuth()
    navigate('/login')
  }

  const handleCreate = async (formData: ExpenseFormData) => {
    await createMutation.mutateAsync({
      ...formData,
      category: formData.category as Category,
      paymentMethod: formData.paymentMethod as PaymentMethod,
    })
    setMode('list')
  }

  const handleUpdate = async (formData: ExpenseFormData) => {
    if (!editingExpense) return
    await updateMutation.mutateAsync({
      ...formData,
      category: formData.category as Category,
      paymentMethod: formData.paymentMethod as PaymentMethod,
    })
    setMode('list')
    setEditingExpense(null)
  }

  const handleDelete = async (id: string) => {
    if (!window.confirm('Delete this expense?')) return
    setDeletingId(id)
    try { await deleteMutation.mutateAsync(id) }
    finally { setDeletingId(null) }
  }

  return (
    <div className="min-h-screen bg-gray-50">
      {/* Header */}
      <header className="bg-white shadow-sm sticky top-0 z-10">
        <div className="max-w-3xl mx-auto px-4 py-3 flex items-center justify-between">
          <h1 className="text-lg font-bold text-indigo-700">AI Expense Tracker</h1>
          <div className="flex gap-2">
            {mode === 'list' && (
              <Button onClick={() => setMode('create')}>+ Add</Button>
            )}
            {mode !== 'list' && (
              <Button variant="ghost" onClick={() => { setMode('list'); setEditingExpense(null) }}>
                Cancel
              </Button>
            )}
            <Link to="/change-password">
              <Button variant="ghost">Change password</Button>
            </Link>
            <Button variant="ghost" onClick={handleLogout}>Logout</Button>
          </div>
        </div>
      </header>

      <main className="max-w-3xl mx-auto px-4 py-6">
        {/* Create / Edit form */}
        {(mode === 'create' || mode === 'edit') && (
          <div className="bg-white rounded-2xl shadow-sm p-6 mb-6">
            <h2 className="text-base font-semibold text-gray-800 mb-4">
              {mode === 'create' ? 'Add New Expense' : 'Edit Expense'}
            </h2>
            <ExpenseForm
              initial={editingExpense ?? undefined}
              onSubmit={mode === 'create' ? handleCreate : handleUpdate}
              isSubmitting={createMutation.isPending || updateMutation.isPending}
            />
          </div>
        )}

        {/* Filters */}
        {mode === 'list' && (
          <div className="bg-white rounded-2xl shadow-sm p-4 mb-4 grid grid-cols-2 gap-3 sm:grid-cols-4">
            <Select
              label="Category"
              placeholder="All categories"
              options={ALL_CATEGORIES.map((c) => ({ value: c, label: CATEGORY_LABELS[c as Category] }))}
              value={filterCategory}
              onChange={(e) => { setFilterCategory(e.target.value as Category); setPage(0) }}
            />
            <Select
              label="Payment"
              placeholder="All methods"
              options={ALL_PAYMENT_METHODS.map((m) => ({ value: m, label: PAYMENT_METHOD_LABELS[m as PaymentMethod] }))}
              value={filterPayment}
              onChange={(e) => { setFilterPayment(e.target.value as PaymentMethod); setPage(0) }}
            />
            <Input
              label="From"
              type="date"
              value={filterFrom}
              onChange={(e) => { setFilterFrom(e.target.value); setPage(0) }}
            />
            <Input
              label="To"
              type="date"
              value={filterTo}
              onChange={(e) => { setFilterTo(e.target.value); setPage(0) }}
            />
          </div>
        )}

        {/* Expense list */}
        {mode === 'list' && (
          <>
            {isLoading && <p className="text-center text-gray-400 py-12">Loading...</p>}
            {isError && <p className="text-center text-red-500 py-12">Failed to load expenses.</p>}
            {data && data.data.length === 0 && (
              <p className="text-center text-gray-400 py-12">No expenses found. Add your first one!</p>
            )}
            <div className="space-y-3">
              {data?.data.map((expense) => (
                <ExpenseCard
                  key={expense.expenseId}
                  expense={expense}
                  onEdit={(e) => { setEditingExpense(e); setMode('edit') }}
                  onDelete={handleDelete}
                  isDeleting={deletingId === expense.expenseId}
                />
              ))}
            </div>

            {/* Pagination */}
            {data && data.meta.totalPages > 1 && (
              <div className="flex items-center justify-center gap-3 mt-6">
                <Button
                  variant="ghost"
                  disabled={page === 0}
                  onClick={() => setPage((p) => p - 1)}
                >
                  Previous
                </Button>
                <span className="text-sm text-gray-500">
                  Page {page + 1} of {data.meta.totalPages}
                </span>
                <Button
                  variant="ghost"
                  disabled={page + 1 >= data.meta.totalPages}
                  onClick={() => setPage((p) => p + 1)}
                >
                  Next
                </Button>
              </div>
            )}
          </>
        )}
      </main>
    </div>
  )
}
