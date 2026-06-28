# Skill: React + TypeScript

Standards and patterns for the AI Personal Expense Tracker — expense-ui.

---

## Project Structure

```
expense-ui/src/
├── api/
│   ├── axiosInstance.ts     # authApi + expenseApi instances, 401 interceptor
│   ├── authApi.ts           # login, register, refresh, logout
│   └── expenseApi.ts        # list, getById, create, update, remove
├── components/
│   ├── expenses/
│   │   ├── ExpenseCard.tsx
│   │   └── ExpenseForm.tsx
│   ├── ui/
│   │   ├── Button.tsx
│   │   ├── Input.tsx
│   │   └── Select.tsx
│   └── ProtectedRoute.tsx
├── hooks/
│   ├── useExpenses.ts       # React Query hooks (useExpenseList, useCreateExpense, etc.)
│   ├── useSilentRefresh.ts  # Runs on mount — exchanges httpOnly cookie for access token
│   └── useIdleLogout.ts     # 5-minute idle logout
├── pages/
│   ├── LoginPage.tsx
│   ├── RegisterPage.tsx
│   └── ExpensesPage.tsx
├── schemas/
│   ├── authSchemas.ts       # loginSchema, registerSchema (Zod)
│   └── expenseSchema.ts     # expenseSchema (Zod)
├── store/
│   └── authStore.ts         # Zustand — accessToken + userId in memory only
└── types/
    └── index.ts             # Expense, Category, PaymentMethod, PagedResponse, etc.
```

---

## Auth Architecture — MUST UNDERSTAND

```
Access token  → Zustand memory (cleared on page refresh — by design)
Refresh token → httpOnly + Secure + SameSite=Strict cookie (JS cannot read it)

On page load:
  useSilentRefresh() → POST /api/v1/auth/refresh (cookie sent automatically)
                     → sets accessToken in Zustand store
                     → sets isInitializing = false

On 401 from expense-service:
  axios interceptor → POST /api/v1/auth/refresh automatically
                    → replays the failed request with new token
```

**Why not localStorage?** XSS can steal localStorage tokens. JS cannot read httpOnly cookies, so the refresh token is safe from XSS.

---

## Zustand Store Pattern

```typescript
// Access token lives in memory only — never localStorage or sessionStorage
export const useAuthStore = create<AuthStore>((set) => ({
  accessToken: null,
  userId: null,
  isAuthenticated: false,
  isInitializing: true,      // true until useSilentRefresh completes

  setAuth: (accessToken, userId) =>
    set({ accessToken, userId, isAuthenticated: true }),

  clearAuth: () =>
    set({ accessToken: null, userId: null, isAuthenticated: false }),

  setInitializing: (val) => set({ isInitializing: val }),
}))
```

---

## React Query Patterns

```typescript
// Query key factory — all keys in one place
export const EXPENSE_KEYS = {
  all: ['expenses'] as const,
  list: (params: ListParams) => ['expenses', 'list', params] as const,
  detail: (id: string) => ['expenses', 'detail', id] as const,
}

// Invalidate the whole 'expenses' tree after any mutation
const qc = useQueryClient()
qc.invalidateQueries({ queryKey: EXPENSE_KEYS.all })
```

---

## Zod Validation — Must Mirror Backend

Password policy (matches `PasswordPolicyValidator.java`):
```typescript
const passwordSchema = z.string()
  .min(8).max(72)
  .regex(/[A-Z]/, 'Must contain at least one uppercase letter')
  .regex(/[0-9]/, 'Must contain at least one digit')
  .regex(/[!@#$%^&*()_+\-=\[\]{};':"\\|,.<>/?]/, 'Must contain at least one special character')
```

Expense amount (matches `@DecimalMin("0.01")` + `@Digits` on backend):
```typescript
amount: z.string()
  .min(1, 'Amount is required')
  .refine((v) => !isNaN(parseFloat(v)) && parseFloat(v) > 0, 'Must be positive')
  .refine((v) => /^\d+(\.\d{1,2})?$/.test(v), 'At most 2 decimal places')
```

Date (matches `@PastOrPresent` on backend):
```typescript
expenseDate: z.string()
  .refine((v) => !isNaN(Date.parse(v)), 'Enter a valid date')
  .refine((v) => new Date(v) <= new Date(), 'Date cannot be in the future')
```

---

## Axios Interceptor Pattern

```typescript
// On 401, silent refresh then replay — only once per request
expenseApi.interceptors.response.use(
  (res) => res,
  async (error: AxiosError) => {
    const original = error.config as InternalAxiosRequestConfig & { _retry?: boolean }

    if (error.response?.status === 401 && !original._retry) {
      original._retry = true
      // ... refresh and replay
    }
    return Promise.reject(error)
  }
)
```

---

## ProtectedRoute Pattern

```typescript
export function ProtectedRoute({ children }: { children: React.ReactNode }) {
  const { isAuthenticated, isInitializing } = useAuthStore()

  // Show spinner while silent refresh is in flight — not redirect
  if (isInitializing) return <LoadingSpinner />

  return isAuthenticated ? <>{children}</> : <Navigate to="/login" replace />
}
```

---

## Common Pitfalls in This Project

| Pitfall | Fix |
|---------|-----|
| Redirecting to /login before silent refresh completes | Check `isInitializing` first in ProtectedRoute |
| `jwt-decode` missing from package.json | It's a dependency — run `npm install` after adding it |
| Cookie not sent on cross-origin refresh | `authApi` must have `withCredentials: true` |
| Stale token after password change | `clearAuth()` in Zustand, then redirect to /login |
| `@RequestParam` name on backend | Always pass filter params as query string, not body |
| Amount as number vs string | Send as string to avoid float precision issues; backend parses to BigDecimal |
