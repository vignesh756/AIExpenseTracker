# Skill: SQL / PostgreSQL

Standards for database design in the AI Personal Expense Tracker — expense-service (PostgreSQL 15).

---

## Migration Conventions

| Rule | Detail |
|------|--------|
| Tool | Flyway — files in `src/main/resources/db/migration/` |
| Naming | `V{n}__{description}.sql` — two underscores, snake_case description |
| Current state | V1 (users), V2 (expenses + CHECK constraints), V3 (indexes), V4 (currency VARCHAR fix) |
| Next version | **V5** |
| ddl-auto | `validate` — Hibernate never modifies schema, Flyway owns all DDL |
| Never | Edit existing migration files — always add a new Vn migration |

---

## Schema Decisions

### Why VARCHAR + CHECK, not PostgreSQL ENUM
```sql
-- ✅ Used in this project
category VARCHAR(50) NOT NULL,
CONSTRAINT chk_expense_category
    CHECK (category IN ('FOOD','GROCERY','SHOPPING','FUEL','TRAVEL',
                        'ENTERTAINMENT','MEDICAL','BILLS','EDUCATION','OTHER'))

-- ❌ Not used — adding a value requires ALTER TYPE which can lock the table
-- category task_category NOT NULL
```
Adding a new category = one migration with `ALTER TABLE expenses DROP CONSTRAINT chk_expense_category; ALTER TABLE expenses ADD CONSTRAINT ...`. No type recreation needed.

### Why NUMERIC(12,2) for amount
```sql
amount NUMERIC(12,2) NOT NULL  -- Up to 9,999,999,999.99
-- NEVER use FLOAT or DOUBLE — floating-point rounding corrupts money values
```

### Why UUID primary keys
```sql
expense_id UUID PRIMARY KEY DEFAULT gen_random_uuid()
-- Predictable integer IDs are an enumeration vulnerability
-- gen_random_uuid() uses pgcrypto — no sequence, no gaps
```

---

## Current Schema

### users (shadow table — populated from JWT sub on first expense)
```sql
CREATE TABLE users (
    user_id    UUID        PRIMARY KEY,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
```

### expenses
```sql
CREATE TABLE expenses (
    expense_id     UUID           PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id        UUID           NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    shop_name      VARCHAR(255)   NOT NULL,
    category       VARCHAR(50)    NOT NULL,
    amount         NUMERIC(12,2)  NOT NULL,
    payment_method VARCHAR(50)    NOT NULL,
    expense_date   DATE           NOT NULL,
    notes          VARCHAR(1000),
    currency       VARCHAR(3)     NOT NULL DEFAULT 'INR',
    created_at     TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_expense_category     CHECK (category IN (...)),
    CONSTRAINT chk_expense_payment      CHECK (payment_method IN (...)),
    CONSTRAINT chk_expense_amount       CHECK (amount > 0),
    CONSTRAINT chk_currency_format      CHECK (currency ~ '^[A-Z]{3}$')
);
```

### Indexes (V3)
```sql
CREATE INDEX idx_expenses_user_date     ON expenses(user_id, expense_date DESC);
CREATE INDEX idx_expenses_user_category ON expenses(user_id, category);
CREATE INDEX idx_expenses_user_payment  ON expenses(user_id, payment_method);
CREATE INDEX idx_expenses_user_date_asc ON expenses(user_id, expense_date ASC);
```

---

## Adding a New Category or Payment Method

Create `V5__add_category_xxx.sql`:
```sql
ALTER TABLE expenses DROP CONSTRAINT chk_expense_category;
ALTER TABLE expenses ADD CONSTRAINT chk_expense_category
    CHECK (category IN ('FOOD','GROCERY','SHOPPING','FUEL','TRAVEL',
                        'ENTERTAINMENT','MEDICAL','BILLS','EDUCATION','OTHER','NEW_VALUE'));
```

Also update:
- `Category.java` enum
- `ALL_CATEGORIES` in `expense-ui/src/types/index.ts`
- `CATEGORY_LABELS` in `expense-ui/src/types/index.ts`

---

## Adding a Column

```sql
-- ✅ NOT NULL requires a DEFAULT for existing rows
ALTER TABLE expenses ADD COLUMN is_recurring BOOLEAN NOT NULL DEFAULT false;

-- ✅ Nullable column — no DEFAULT needed
ALTER TABLE expenses ADD COLUMN merchant_id UUID REFERENCES merchants(id) ON DELETE SET NULL;

-- ❌ Fails on non-empty table
ALTER TABLE expenses ADD COLUMN is_recurring BOOLEAN NOT NULL;
```

---

## Common Pitfalls in This Project

| Pitfall | Fix |
|---------|-----|
| `CHAR(3)` vs `VARCHAR(3)` Hibernate mismatch | Currency column must be `VARCHAR(3)` — see V4 migration |
| Missing `authSource=admin` in MongoDB URI | `mongodb://root:pass@host:27017/auth_db?authSource=admin` |
| Editing existing migration | NEVER — Flyway will fail with checksum error. Always add V{n+1} |
| Integer primary key | Use UUID + `gen_random_uuid()` — prevents enumeration |
| FLOAT for amount | Use `NUMERIC(12,2)` — float has rounding errors for money |
