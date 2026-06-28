-- Primary: list expenses sorted by date desc (default sort)
CREATE INDEX idx_expenses_user_date
    ON expenses (user_id, expense_date DESC);

-- Category filter
CREATE INDEX idx_expenses_user_category
    ON expenses (user_id, category);

-- Payment method filter
CREATE INDEX idx_expenses_user_payment_method
    ON expenses (user_id, payment_method);

-- Date range queries (ASC for BETWEEN scans)
CREATE INDEX idx_expenses_user_date_range
    ON expenses (user_id, expense_date ASC);
