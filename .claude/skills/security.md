# Skill: Security

Security standards for the AI Personal Expense Tracker — OWASP Top 10 compliance, JWT handling, and authorization patterns.

---

## Architecture Security Model

```
Browser
  │  httpOnly cookie (refresh token) — JS cannot read
  │  Authorization: Bearer <access token> — memory only, never localStorage
  ▼
auth-service (port 8081)
  │  Signs JWT with RSA private key (RS256)
  │  Stores BCrypt(cost=12) hashed refresh token in MongoDB
  ▼
expense-service (port 8082)
  │  Fetches RSA public key from auth-service JWKS endpoint at startup
  │  Verifies JWT signature — cannot forge tokens even if compromised
  ▼
expense-ai-service (port 8083) — Phase 3
```

---

## JWT Security Rules

| Rule | Implementation |
|------|---------------|
| Algorithm | RS256 (asymmetric) — expense-service can verify but not forge |
| Access token storage | Zustand memory only — cleared on page refresh |
| Refresh token storage | httpOnly + Secure + SameSite=Strict cookie |
| Cookie Path | `/api/v1/auth` — cookie only sent to auth endpoints |
| Access token expiry | 15 minutes |
| Refresh token expiry | 7 days |
| Token rotation | Every refresh call rotates the refresh token (old one invalidated) |
| Dev mode | JwtService auto-generates ephemeral key pair when env vars are blank |

---

## Ownership Enforcement — Return 404, Not 403

```java
// ✅ Prevents resource enumeration
// Attacker calling GET /api/v1/expenses/{random-id} gets 404 regardless
// — cannot determine if the expense exists or belongs to someone else
private Expense findOwnedExpense(UUID expenseId, UUID userId) {
    return expenseRepository.findByExpenseIdAndUserUserId(expenseId, userId)
        .orElseThrow(() -> new ResourceNotFoundException("Expense not found"));
}

// ❌ Never do this — reveals the resource exists
if (expense.getUserId() != userId) throw new AccessDeniedException("Forbidden");
```

---

## userId From SecurityContext — Never From Request

```java
// ✅ userId comes from verified JWT claim — cannot be spoofed
UUID userId = SecurityUtils.getCurrentUserId();

// ❌ Never — client can send any userId they want
UUID userId = request.getUserId();
```

---

## Password Policy

Enforced in two places (must stay in sync):

**Backend** — `PasswordPolicyValidator.java`:
- Minimum 8, maximum 72 characters (BCrypt limit)
- At least one uppercase letter
- At least one digit
- At least one special character `!@#$%^&*()_+-=[]{}...`
- BCrypt cost factor: 12 (not default 10)

**Frontend** — `authSchemas.ts`:
- Same rules via Zod regex — client-side UX only, never the security boundary

---

## Rate Limiting

```java
// RateLimitFilter.java — applies only to /login and /register
// 10 requests per minute per IP using Bucket4j + ConcurrentHashMap
// Returns 429 with JSON body on limit exceeded
// Purpose: slow down credential stuffing attacks
```

---

## CORS Configuration

```java
// Both services:
config.setAllowedOrigins(List.of(corsAllowedOrigins));   // From env var — never hardcoded
config.setAllowCredentials(true);    // Required for httpOnly cookie on cross-origin
// Never use allowedOrigins("*") with allowCredentials(true) — browsers reject it
```

---

## Error Response Security Rules

```java
// ✅ Log full details internally, return generic message externally
@ExceptionHandler(Exception.class)
public ApiError handleUnexpected(Exception ex, HttpServletRequest req) {
    log.error("Unhandled exception at {}: {}", req.getRequestURI(), ex.getMessage(), ex);
    return new ApiError(Instant.now(), 500, "INTERNAL_ERROR",
        "An unexpected error occurred",   // Generic — no stack trace, no internal detail
        req.getRequestURI());
}

// ✅ Never expose: stack traces, SQL errors, internal class names, server paths
```

---

## X-Correlation-ID Tracing

Both services implement `CorrelationIdFilter` (`@Order(1)`):
- Reads `X-Correlation-ID` request header or generates UUID
- Sets in MDC for log pattern: `[%X{correlationId}]`
- Copies to response header
- Enables tracing a request across auth-service → expense-service logs

---

## OWASP Top 10 Coverage

| Risk | Mitigation in This Project |
|------|--------------------------|
| A01 Broken Access Control | Ownership check via `findByExpenseIdAndUserUserId`; userId from JWT only |
| A02 Cryptographic Failures | RS256 asymmetric JWT; BCrypt cost 12; httpOnly cookie; HTTPS in production |
| A03 Injection | Spring Data JPA with `@Param` named bindings — no string concatenation in queries |
| A04 Insecure Design | 404 for ownership mismatch (not 403); refresh token rotation; rate limiting |
| A05 Security Misconfiguration | STATELESS session; CSRF disabled only for stateless API; explicit CORS allowlist |
| A07 Auth Failures | Rate limit on /login + /register; BCrypt; token rotation |
| A09 Logging Failures | Correlation ID in all logs; PII never logged; stack traces internal only |

---

## Common Security Mistakes to Avoid

| Mistake | Risk | Fix |
|---------|------|-----|
| `permitAll("/.well-known/jwks.json")` | Wrong path — Security blocks JWKS | Use full path `/api/v1/auth/.well-known/jwks.json` |
| Stack trace in API response | Leaks implementation details | Log internally, return generic message |
| `allowedOrigins("*")` with credentials | Browser blocks CORS preflight | Use specific origin from env var |
| userId in request body | Client can impersonate any user | Always use `SecurityUtils.getCurrentUserId()` |
| 403 for wrong-owner resource | Confirms resource exists (enumeration) | Return 404 |
| Logging `password` or `token` | PII/secrets in log files | Log userId and outcome only |
