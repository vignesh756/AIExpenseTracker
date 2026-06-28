# Session Handoff
# OVERWRITE this file completely at the end of every session.

## Last session
Date: 2026-06-28
Work done: Requirement Analysis → HLD → LLD → Database Design → API Contracts
Status: All design complete. No implementation code written yet.

## Decisions locked this session
- MongoDB for auth-service, PostgreSQL for expense-service
- RS256 JWT asymmetric signing — JWKS endpoint for downstream validation
- httpOnly cookie (refresh token) + Zustand memory (access token)
- Hard delete. No password reset Phase 1. Password policy validated UI + backend.
- Single active session per user via embedded refresh token in MongoDB document
- Silent refresh on page mount. 5-min idle logout.

## What was completed
- Requirement Analysis (12 sections)
- HLD with architecture diagram
- LLD with package structure diagram
- Database Design — MongoDB schema + PostgreSQL DDL + Flyway migrations
- API Contracts — all 11 endpoints fully specified
- CONTEXT.md, PROJECT_STATE.md, SESSION_HANDOFF.md updated for expense-tracker

## Pending — next session starts here
- No application code exists yet
- Monorepo scaffolding not done yet
- Implementation order:
    1. Create monorepo folder structure + Maven parent POM
    2. auth-service — full implementation
    3. expense-service — full implementation
    4. expense-ai-service — scaffold only
    5. expense-ui — full implementation
    6. Docker Compose
    7. Tests
    8. CI/CD (GitHub Actions)

## Do NOT re-derive these facts
- Package root: com.expensetracker (NOT com.taskflow)
- auth-service port: 8081, expense-service: 8082, ai-service: 8083, ui: 3000
- Next Flyway migration: V1 (nothing exists yet)
- MongoDB collection: users (auth_db)
- PostgreSQL database: expense_db
- No application code exists — do not assume any files exist

## How to start next session
Tell Claude: "Read CONTEXT.md, PROJECT_STATE.md, SESSION_HANDOFF.md. Then begin implementation."
