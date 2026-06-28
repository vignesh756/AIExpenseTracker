CREATE TABLE expenses (
    expense_id     UUID           NOT NULL DEFAULT gen_random_uuid(),
    user_id        UUID           NOT NULL,
    shop_name      VARCHAR(255)   NOT NULL,
    category       VARCHAR(50)    NOT NULL,
    amount         NUMERIC(12, 2) NOT NULL,
    payment_method VARCHAR(50)    NOT NULL,
    expense_date   DATE           NOT NULL,
    notes          VARCHAR(1000),
    currency       CHAR(3)        NOT NULL DEFAULT 'INR',
    created_at     TIMESTAMP      NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMP      NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_expenses
        PRIMARY KEY (expense_id),

    CONSTRAINT fk_expenses_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE,

    CONSTRAINT chk_amount_positive
        CHECK (amount > 0),

    CONSTRAINT chk_category CHECK (category IN (
        'FOOD','GROCERY','SHOPPING','FUEL','TRAVEL',
        'ENTERTAINMENT','MEDICAL','BILLS','EDUCATION','OTHER'
    )),

    CONSTRAINT chk_payment_method CHECK (payment_method IN (
        'CASH','CREDIT_CARD','DEBIT_CARD',
        'UPI_BANK','UPI_CREDIT_CARD','NET_BANKING'
    )),

    CONSTRAINT chk_currency_format
        CHECK (currency ~ '^[A-Z]{3}$'),

    CONSTRAINT chk_expense_date_not_future
        CHECK (expense_date <= CURRENT_DATE)
);

COMMENT ON COLUMN expenses.amount        IS 'NUMERIC(12,2) — never FLOAT. Maps to BigDecimal in Java.';
COMMENT ON COLUMN expenses.currency      IS 'ISO 4217. Defaults to INR. Hidden in Phase 1 UI.';
