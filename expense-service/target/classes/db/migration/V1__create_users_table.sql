-- Shadow users table.
-- user_id mirrors the UUID issued by auth-service (JWT sub claim).
-- Populated automatically on first expense creation for a user.
-- Never written to from auth-service directly.
CREATE TABLE users (
    user_id    UUID      NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_users PRIMARY KEY (user_id)
);

COMMENT ON TABLE  users            IS 'Shadow user table. user_id = auth-service JWT sub claim.';
COMMENT ON COLUMN users.user_id    IS 'UUID from JWT sub. Not generated here.';
COMMENT ON COLUMN users.created_at IS 'Timestamp of first expense creation for this user.';
