import { describe, it, expect } from 'vitest'
import { registerSchema, loginSchema } from '../schemas/authSchemas'

describe('registerSchema', () => {
  it('passes for a valid payload', () => {
    const result = registerSchema.safeParse({
      email: 'user@test.com',
      password: 'Pass1234!',
      confirmPassword: 'Pass1234!',
    })
    expect(result.success).toBe(true)
  })

  it('fails when passwords do not match', () => {
    const result = registerSchema.safeParse({
      email: 'user@test.com',
      password: 'Pass1234!',
      confirmPassword: 'DifferentPass1!',
    })
    expect(result.success).toBe(false)
    const errors = result.error!.flatten().fieldErrors
    expect(errors).toHaveProperty('confirmPassword')
  })

  it('fails for weak password (no uppercase)', () => {
    const result = registerSchema.safeParse({
      email: 'user@test.com',
      password: 'nouppercasepass1!',
      confirmPassword: 'nouppercasepass1!',
    })
    expect(result.success).toBe(false)
  })

  it('fails for invalid email', () => {
    const result = registerSchema.safeParse({
      email: 'not-an-email',
      password: 'Pass1234!',
      confirmPassword: 'Pass1234!',
    })
    expect(result.success).toBe(false)
  })
})

describe('loginSchema', () => {
  it('passes for valid credentials', () => {
    const result = loginSchema.safeParse({ email: 'user@test.com', password: 'Pass1234!' })
    expect(result.success).toBe(true)
  })

  it('fails when password is empty', () => {
    const result = loginSchema.safeParse({ email: 'user@test.com', password: '' })
    expect(result.success).toBe(false)
  })
})
