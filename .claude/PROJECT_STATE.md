# Project State
# AUTO-UPDATED after every completed task. This file is the single source of truth.
# If this contradicts what you think you know — THIS FILE WINS.

## Project
AI Personal Expense Tracker — monorepo at claudeAiProject/

## auth-service — MongoDB (auth_db) — IMPLEMENTED ✓
Collection: users
  - Embedded refreshToken: {tokenHash, expiresAt, issuedAt}
  - Embedded passwordResetToken: {tokenHash, expiresAt, issuedAt} — added 2026-06-28
Port: 8081

## expense-service — PostgreSQL (expense_db) — IMPLEMENTED ✓
Migrations applied: V1 (users), V2 (expenses + CHECK constraints), V3 (4 indexes), V4 (currency VARCHAR fix)
Port: 8082

## expense-ai-service — SCAFFOLDED ✓ (Phase 3)
Port: 8083

## expense-ui — IMPLEMENTED ✓ (React 18 + Vite + Tailwind)
Port: 3000 (dev) / 80 (nginx in Docker)

## Observability — IMPLEMENTED ✓
Prometheus: port 9090 — scrapes /actuator/prometheus from both Spring Boot services
Grafana: port 3001 — admin/admin — Prometheus datasource auto-provisioned
Config: monitoring/prometheus.yml
  - Dev (services local): targets use host.docker.internal:8081 / host.docker.internal:8082
  - Docker (services containerised): change targets to auth-service:8081 / expense-service:8082

## API Endpoints
### auth-service (/api/v1/auth)
POST /register          → 201
POST /login             → 200 + Set-Cookie (refreshToken httpOnly)
POST /refresh           → 200 (reads httpOnly cookie)
POST /logout            → 204
POST /forgot-password   → 200 (always — no email enumeration; dev mode returns resetToken in body)
POST /reset-password    → 200 | 401 (invalid/expired token) | 422 (same as current password)
GET  /.well-known/jwks.json → 200

### expense-service (/api/v1/expenses)
GET    /        → 200 PagedResponse (filters: category, paymentMethod, from, to, page, size)
POST   /        → 201
GET    /{id}    → 200 | 404
PUT    /{id}    → 200 | 404
DELETE /{id}    → 204 | 404

## Frontend Routes
/login           → LoginPage (has "Forgot password?" link)
/register        → RegisterPage
/forgot-password → ForgotPasswordPage
/reset-password  → ResetPasswordPage
/expenses        → ExpensesPage (protected — redirects to /login if unauthenticated)
*                → redirect to /expenses

## Environment Variables (corrected)
### auth-service
MONGODB_URI=mongodb://root:rootpassword@localhost:27017/auth_db?authSource=admin
JWT_PRIVATE_KEY_PEM=<RSA private key PEM>   (blank = ephemeral key auto-generated in dev)
JWT_PUBLIC_KEY_PEM=<RSA public key PEM>     (blank = ephemeral key auto-generated in dev)
JWT_ACCESS_TOKEN_EXPIRY_MINUTES=15
JWT_REFRESH_TOKEN_EXPIRY_DAYS=7
PASSWORD_RESET_TOKEN_EXPIRY_MINUTES=15
RATE_LIMIT_RPM=10

### expense-service
DATABASE_URL=jdbc:postgresql://localhost:5432/expense_db
DATABASE_USERNAME=expense_user
DATABASE_PASSWORD=expense_pass
AUTH_JWKS_URI=http://localhost:8081/api/v1/auth/.well-known/jwks.json

### expense-ui
VITE_API_BASE_URL=http://localhost:8082
VITE_AUTH_BASE_URL=http://localhost:8081

## Known Constraints
- Single active session per user (one refresh token embedded in MongoDB document)
- Hard delete on expenses — no recovery
- Forgot-password token is returned in API response in dev mode (no email service)
- Currency column exists in expenses table but hidden in UI (default INR)
- No API Gateway in Phase 1

## Decisions Log
2026-06-28 — MongoDB for auth-service (users + embedded refresh token)
2026-06-28 — PostgreSQL for expense-service
2026-06-28 — RS256 asymmetric JWT; JWKS endpoint at /api/v1/auth/.well-known/jwks.json
2026-06-28 — httpOnly cookie for refresh token, Zustand memory for access token
2026-06-28 — Hard delete on expenses
2026-06-28 — Password policy: 8-72 chars, uppercase, digit, special char
2026-06-28 — Ephemeral RSA key pair auto-generated in JwtService when env vars are blank (dev mode)
2026-06-28 — currency column changed from CHAR(3)/bpchar to VARCHAR(3) via V4 migration
2026-06-28 — @RequestParam name attributes explicit on all controller params (no -parameters flag)
2026-06-28 — Ownership mismatch returns 404 (not 403) to prevent resource enumeration
2026-06-28 — Forgot-password: 422 SAME_PASSWORD if new == current; 401 INVALID_TOKEN if expired
2026-06-28 — Prometheus uses host.docker.internal to reach locally-running Spring Boot services

## Files Modified This Session (2026-06-28)
### Logging + Prometheus additions
- auth-service/pom.xml — added micrometer-registry-prometheus
- expense-service/pom.xml — added micrometer-registry-prometheus
- auth-service/src/main/resources/application.yml — actuator endpoints, log levels
- expense-service/src/main/resources/application.yml — actuator endpoints, log levels
- auth-service/.../service/AuthService.java — debug/info/warn logging throughout
- auth-service/.../service/TokenService.java — debug/info/warn/error logging throughout
- auth-service/.../security/RateLimitFilter.java — added Logger field + log statements
- expense-service/.../service/ExpenseService.java — debug/info/warn logging throughout
- expense-service/.../service/UserProvisioningService.java — info log on first provision
- expense-service/.../security/JwksKeyProvider.java — debug/error logging + null checks
- auth-service/.../exception/GlobalExceptionHandler.java — warn/debug per exception type
- expense-service/.../exception/GlobalExceptionHandler.java — warn/debug per exception type
- auth-service/.../config/SecurityConfig.java — permitAll for /actuator/prometheus,metrics,info
- expense-service/.../config/SecurityConfig.java — same
- NEW: auth-service/.../util/RequestLoggingFilter.java — logs every request with status + ms
- NEW: expense-service/.../util/RequestLoggingFilter.java — same

### Forgot password feature
- NEW: auth-service/.../document/PasswordResetTokenEmbedded.java
- NEW: auth-service/.../dto/request/ForgotPasswordRequest.java
- NEW: auth-service/.../dto/request/ResetPasswordRequest.java
- NEW: auth-service/.../exception/SamePasswordException.java
- NEW: auth-service/.../service/PasswordResetService.java
- auth-service/.../document/UserDocument.java — added passwordResetToken field
- auth-service/.../controller/AuthController.java — added /forgot-password, /reset-password
- auth-service/.../exception/GlobalExceptionHandler.java — added SamePasswordException handler
- auth-service/.../config/SecurityConfig.java — permitAll for new endpoints
- auth-service/src/main/resources/application.yml — password-reset.token-expiry-minutes
- NEW: expense-ui/src/pages/ForgotPasswordPage.tsx
- NEW: expense-ui/src/pages/ResetPasswordPage.tsx
- expense-ui/src/pages/LoginPage.tsx — added "Forgot password?" link
- expense-ui/src/schemas/authSchemas.ts — forgotPasswordSchema, resetPasswordSchema
- expense-ui/src/api/authApi.ts — forgotPassword(), resetPassword()
- expense-ui/src/App.tsx — /forgot-password and /reset-password routes

### Dockerfiles + CI fixes
- auth-service/Dockerfile — maven:3.9 image, correct COPY paths from project root
- expense-service/Dockerfile — same
- expense-ai-service/Dockerfile — same
- expense-ui/tsconfig.json — added "types": ["vite/client"] for import.meta.env
- monitoring/prometheus.yml — fixed labels indentation; host.docker.internal targets
- docker-compose.yml — added prometheus + grafana services + volumes
