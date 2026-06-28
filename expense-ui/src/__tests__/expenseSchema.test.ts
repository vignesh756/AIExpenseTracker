import { describe, it, expect } from 'vitest'
import { expenseSchema } from '../schemas/expenseSchema'

const valid = {
  shopName: 'Dmart',
  category: 'GROCERY',
  amount: '500.00',
  paymentMethod: 'UPI_BANK',
  expenseDate: '2026-06-28',
}

describe('expenseSchema', () => {
  it('passes for a complete valid payload', () => {
    expect(expenseSchema.safeParse(valid).success).toBe(true)
  })

  it('fails when shopName is blank', () => {
    expect(expenseSchema.safeParse({ ...valid, shopName: '' }).success).toBe(false)
  })

  it('fails when amount is zero', () => {
    expect(expenseSchema.safeParse({ ...valid, amount: '0' }).success).toBe(false)
  })

  it('fails when amount has more than 2 decimal places', () => {
    expect(expenseSchema.safeParse({ ...valid, amount: '10.123' }).success).toBe(false)
  })

  it('fails for a future date', () => {
    expect(expenseSchema.safeParse({ ...valid, expenseDate: '2099-01-01' }).success).toBe(false)
  })

  it('fails for an invalid category', () => {
    expect(expenseSchema.safeParse({ ...valid, category: 'INVALID' }).success).toBe(false)
  })
})
