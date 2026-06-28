import type { Expense } from '../../types'
import { CATEGORY_LABELS, PAYMENT_METHOD_LABELS } from '../../types'
import { Button } from '../ui/Button'

interface ExpenseCardProps {
  expense: Expense
  onEdit: (expense: Expense) => void
  onDelete: (id: string) => void
  isDeleting: boolean
}

export function ExpenseCard({ expense, onEdit, onDelete, isDeleting }: ExpenseCardProps) {
  return (
    <div className="rounded-lg border border-gray-200 bg-white p-4 shadow-sm hover:shadow-md transition-shadow">
      <div className="flex items-start justify-between gap-2">
        <div className="flex-1 min-w-0">
          <p className="font-semibold text-gray-900 truncate">{expense.shopName}</p>
          <p className="text-xs text-gray-500 mt-0.5">
            {CATEGORY_LABELS[expense.category]} &middot; {PAYMENT_METHOD_LABELS[expense.paymentMethod]}
          </p>
          {expense.notes && (
            <p className="text-xs text-gray-400 mt-1 line-clamp-2">{expense.notes}</p>
          )}
        </div>
        <div className="text-right shrink-0">
          <p className="font-bold text-lg text-indigo-700">
            ₹{Number(expense.amount).toLocaleString('en-IN', { minimumFractionDigits: 2 })}
          </p>
          <p className="text-xs text-gray-400">{expense.expenseDate}</p>
        </div>
      </div>
      <div className="flex gap-2 mt-3 justify-end">
        <Button variant="ghost" onClick={() => onEdit(expense)}>Edit</Button>
        <Button
          variant="danger"
          isLoading={isDeleting}
          onClick={() => onDelete(expense.expenseId)}
        >
          Delete
        </Button>
      </div>
    </div>
  )
}
