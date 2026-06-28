export type Category =
  | 'FOOD' | 'GROCERY' | 'SHOPPING' | 'FUEL' | 'TRAVEL'
  | 'ENTERTAINMENT' | 'MEDICAL' | 'BILLS' | 'EDUCATION' | 'OTHER'

export type PaymentMethod =
  | 'CASH' | 'CREDIT_CARD' | 'DEBIT_CARD'
  | 'UPI_BANK' | 'UPI_CREDIT_CARD' | 'NET_BANKING'

export interface Expense {
  expenseId: string
  shopName: string
  category: Category
  amount: number
  paymentMethod: PaymentMethod
  expenseDate: string   // ISO date: "2026-06-28"
  notes: string | null
  createdAt: string
  updatedAt: string
}

export interface PageMeta {
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface PagedResponse<T> {
  data: T[]
  meta: PageMeta
}

export interface ApiError {
  timestamp: string
  status: number
  code: string
  message: string
  path: string
}

export interface AuthState {
  accessToken: string | null
  userId: string | null
  isAuthenticated: boolean
  isInitializing: boolean
}

export interface ExpenseFilters {
  category?: Category
  paymentMethod?: PaymentMethod
  from?: string
  to?: string
  page: number
  size: number
}

export const CATEGORY_LABELS: Record<Category, string> = {
  FOOD: 'Food', GROCERY: 'Grocery', SHOPPING: 'Shopping',
  FUEL: 'Fuel', TRAVEL: 'Travel', ENTERTAINMENT: 'Entertainment',
  MEDICAL: 'Medical', BILLS: 'Bills', EDUCATION: 'Education', OTHER: 'Other',
}

export const PAYMENT_METHOD_LABELS: Record<PaymentMethod, string> = {
  CASH: 'Cash', CREDIT_CARD: 'Credit Card', DEBIT_CARD: 'Debit Card',
  UPI_BANK: 'UPI Bank', UPI_CREDIT_CARD: 'UPI Credit Card', NET_BANKING: 'Net Banking',
}

export const ALL_CATEGORIES: Category[] = [
  'FOOD','GROCERY','SHOPPING','FUEL','TRAVEL',
  'ENTERTAINMENT','MEDICAL','BILLS','EDUCATION','OTHER',
]

export const ALL_PAYMENT_METHODS: PaymentMethod[] = [
  'CASH','CREDIT_CARD','DEBIT_CARD','UPI_BANK','UPI_CREDIT_CARD','NET_BANKING',
]
