# Project Context (ALWAYS load this first — nothing else until needed)

## What we're building
AI Personal Expense Tracker — multi-service monorepo.
Users register, login, and manage personal expenses. JWT-secured. Per-user data isolation.

## Services
- auth-service    (port 8081) — identity, JWT, MongoDB
- expense-service (port 8082) — expense CRUD, PostgreSQL
- expense-ai-service (port 8083) — scaffolded only, Phase 3
- expense-ui      (port 3000) — React 18 + TypeScript

## Stack
- Backend: Java 21, Spring Boot 3.3.x, RS256 JWT, Spring Security 6
- auth-service DB: MongoDB 7 (users collection, embedded refresh token)
- expense-service DB: PostgreSQL 15, Flyway migrations
- Frontend: React 18, TypeScript, Tailwind CSS, React Query, Zustand, Vite
- Test: JUnit 5 + Testcontainers, Vitest + Playwright
- Container: Docker + Docker Compose
- CI: GitHub Actions

## Package roots
- auth-service:         com.expensetracker.auth
- expense-service:      com.expensetracker.expense
- expense-ai-service:   com.expensetracker.ai

## Key conventions (violations are MUST-FIX)
1. Constructor injection only — no @Autowired on fields
2. Service layer owns all business logic — controllers delegate only
3. Never return entities from API — always use DTOs (Java records)
4. Every controller method needs @PreAuthorize("isAuthenticated()")
5. Test coverage floor: 80% lines
6. Migration naming: V{n}__{snake_case_description}.sql
7. No business logic in @Entity or @Document classes
8. TypeScript: no `any` type without explanatory comment
9. React: no fetch() inside components — always use React Query hooks
10. Every form field needs a <label> with matching htmlFor
11. userId ALWAYS from JWT SecurityContext — NEVER from request body
12. Amount always BigDecimal (Java) / NUMERIC(12,2) (SQL) — never float/double

## Architecture decisions (locked)
- JWT: RS256 asymmetric. auth-service signs. expense-service verifies via JWKS.
- Token storage: access token in Zustand memory, refresh token in httpOnly cookie
- Refresh token: embedded in MongoDB user document (single-document atomic rotation)
- Idle logout: 5 minutes inactivity
- Hard delete on expenses
- Password: 8-72 chars, ≥1 uppercase, ≥1 digit, ≥1 special char — validated UI + backend
- No API Gateway in Phase 1

## Where to find things
- Current schema/API/route state → .claude/PROJECT_STATE.md
- What happened last session    → .claude/SESSION_HANDOFF.md
- Agent definitions             → .claude/agents/{name}-agent.md (load only when activating)
- Skill details                 → .claude/skills/{name}.md (load only when writing that code)
- Full workflow                 → docs/AI_WORKFLOW.md (load only if confused about order)
- HLD / LLD / DB / API design  → docs/ folder

## Context loading protocol — STRICTLY FOLLOW THIS ORDER
On EVERY new task or session start:
  STEP 1: Load .claude/CONTEXT.md              ← you are here (~300 tokens)
  STEP 2: Load .claude/PROJECT_STATE.md        ← ground truth (~150 tokens)
  STEP 3: Load .claude/SESSION_HANDOFF.md      ← what's pending (~100 tokens)
  STEP 4: Load ONLY the agent file for the current task
  STEP 5: Load ONLY the skill file(s) needed for the code being written
  STEP 6: Use `git diff main` to see changes — NEVER read whole source files

Total mandatory context per task: ~600 tokens maximum before touching source code.
NEVER load all agents. NEVER load all skills. NEVER read entire source files.
