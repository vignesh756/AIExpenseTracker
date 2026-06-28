# Project Overview

## What We're Building

A **Task Management Platform** — a realistic, non-trivial web application that exercises every layer of a modern Java Spring Boot + React stack.

This application is intentionally representative of real enterprise software: it has authentication, authorization, relational data, business logic, REST APIs, and a reactive frontend. It's complex enough to demonstrate the full agent workflow without being so large it obscures the AI tooling patterns.

---

## Application: TaskFlow

> **TaskFlow** is a multi-tenant project management tool where teams can manage projects, tasks, sprints, and members — with role-based access control and real-time status updates.

### Core Domain Concepts

```
Organization
    └── Projects (1:N)
            └── Sprints (1:N)
                    └── Tasks (1:N)
                            ├── Assignee (User)
                            ├── Priority (LOW / MEDIUM / HIGH / CRITICAL)
                            ├── Status (TODO / IN_PROGRESS / BLOCKED / DONE)
                            ├── Comments (1:N)
                            └── Attachments (1:N)
```

### User Roles

| Role | Permissions |
|------|------------|
| `OWNER` | Full organization control, billing, member management |
| `ADMIN` | Project creation, member invitation, sprint management |
| `MEMBER` | Task CRUD within assigned projects |
| `VIEWER` | Read-only access to assigned projects |

---

## Feature Scope

### Phase 1 — Foundation (Demo focus)
- [ ] User registration and JWT authentication
- [ ] Organization creation and member invitation
- [ ] Project CRUD with role-based access
- [ ] Task CRUD with priority and status management
- [ ] Basic dashboard with task summary

### Phase 2 — Collaboration
- [ ] Task comments and @mentions
- [ ] Sprint planning board (Kanban view)
- [ ] Activity feed / audit log
- [ ] Email notifications

### Phase 3 — Advanced
- [ ] File attachments (S3)
- [ ] Real-time updates (WebSocket)
- [ ] Reporting and analytics
- [ ] API rate limiting and tenant isolation

---

## Architecture Overview

```
┌─────────────────────────────────────────────────────────────┐
│                        React Frontend                        │
│         TypeScript · Tailwind CSS · React Query             │
└────────────────────────┬────────────────────────────────────┘
                         │ HTTPS / REST
┌────────────────────────▼────────────────────────────────────┐
│                   Spring Boot API Gateway                    │
│         Spring Security · JWT · Rate Limiting               │
├─────────────────────────────────────────────────────────────┤
│                     Service Layer                            │
│    UserService  ProjectService  TaskService  NotifyService  │
├─────────────────────────────────────────────────────────────┤
│                  Spring Data JPA / Hibernate                 │
└────────────────────────┬────────────────────────────────────┘
                         │
              ┌──────────▼──────────┐
              │    PostgreSQL 15     │
              │  (Flyway migrations) │
              └─────────────────────┘
```

### Key Technical Decisions

| Decision | Choice | Rationale |
|----------|--------|-----------|
| Auth mechanism | JWT (stateless) | Scales horizontally, no session store needed |
| ORM strategy | Spring Data JPA + native queries where needed | Productivity + escape hatch for complex queries |
| Migration tool | Flyway | Version-controlled, deterministic schema evolution |
| API style | REST with OpenAPI 3.0 spec | Tooling support, familiar to frontend teams |
| Frontend state | React Query (server state) + Zustand (UI state) | Clear separation of concerns |
| Testing strategy | Unit → Integration (Testcontainers) → E2E (Playwright) | Full pyramid without mocking the database |

---

## Non-Functional Requirements

| Requirement | Target |
|------------|--------|
| API response time (p95) | < 200ms |
| Concurrent users | 1,000 (demo scale) |
| Test coverage | ≥ 80% line coverage |
| Security | OWASP Top 10 compliance |
| Code style | Google Java Style Guide + ESLint Airbnb |
| Documentation | OpenAPI spec auto-generated, Javadoc on public APIs |

---

## What Makes This a Good AI Demo Subject

1. **Multi-layer complexity** — agents must coordinate across database, backend, and frontend layers
2. **Real business logic** — role checks, state machines, validation — not just CRUD
3. **Cross-cutting concerns** — auth, logging, error handling appear everywhere
4. **Test-driven expectations** — every feature needs unit + integration + E2E tests
5. **Realistic constraints** — migrations are irreversible, API contracts must be backward-compatible

These properties force the agent system to demonstrate planning, dependency management, and quality enforcement — not just code generation.
