# AI Workflow — End-to-End Agent Execution

This document describes exactly what happens from the moment a developer gives Claude Code a requirement to the moment a PR-ready change is produced.

---

## The Full Pipeline

```mermaid
flowchart TD
    REQ([👤 Developer Requirement]) --> HOOK_PRE[🔗 pre-implementation hook\nValidate requirement completeness]
    HOOK_PRE --> PLAN[📋 Planner Agent\nDecompose into tasks]
    
    PLAN --> SCHEMA[🗄️ Database Agent\nSchema + Flyway migration]
    
    SCHEMA --> BE[⚙️ Backend Agent\nSpring Boot implementation]
    SCHEMA --> FE[🎨 Frontend Agent\nReact implementation]
    
    BE --> TEST[🧪 Test Agent\nUnit + Integration tests]
    FE --> TEST
    
    TEST --> HOOK_POST[🔗 post-implementation hook\nRun test suite + coverage check]
    HOOK_POST --> REVIEW[🔍 Code Review Agent\nQuality + conventions check]
    
    REVIEW --> SEC[🔒 Security Agent\nVulnerability + OWASP scan]
    
    SEC --> DEVOPS[🚀 DevOps Agent\nDocker + CI/CD updates]
    
    DEVOPS --> HOOK_COMMIT[🔗 before-commit hook\nLint + format + test]
    HOOK_COMMIT --> HOOK_PR[🔗 before-pr hook\nFinal checklist + PR description]
    
    HOOK_PR --> PR([✅ PR-Ready Output])
    
    style REQ fill:#4A90D9,color:#fff
    style PR fill:#27AE60,color:#fff
    style HOOK_PRE fill:#F39C12,color:#fff
    style HOOK_POST fill:#F39C12,color:#fff
    style HOOK_COMMIT fill:#F39C12,color:#fff
    style HOOK_PR fill:#F39C12,color:#fff
    style PLAN fill:#8E44AD,color:#fff
    style BE fill:#2980B9,color:#fff
    style FE fill:#16A085,color:#fff
    style SCHEMA fill:#D35400,color:#fff
    style TEST fill:#C0392B,color:#fff
    style REVIEW fill:#7F8C8D,color:#fff
    style SEC fill:#922B21,color:#fff
    style DEVOPS fill:#1A5276,color:#fff
```

---

## Step-by-Step Walkthrough

### Step 0 — Developer Gives a Requirement

**Input format:**
```
FEATURE: [short name]
DESCRIPTION: [what the user can do]
ACCEPTANCE CRITERIA:
  - [ ] criterion 1
  - [ ] criterion 2
CONSTRAINTS: [tech decisions, deadlines, known gotchas]
```

**Example:**
```
FEATURE: Task Priority Management
DESCRIPTION: Users with MEMBER role or above can set and update task priority.
  Priority levels: LOW, MEDIUM, HIGH, CRITICAL.
  CRITICAL tasks should be highlighted in the UI.
ACCEPTANCE CRITERIA:
  - [ ] Priority field on task create/update API
  - [ ] Priority filter on task list endpoint
  - [ ] Frontend badge component for priority levels
  - [ ] Priority change logged in task activity feed
CONSTRAINTS: Backward-compatible — existing tasks default to MEDIUM priority
```

---

### Step 1 — Pre-Implementation Hook Fires

Before any agent does work, the `pre-implementation` hook validates:
- Requirement has acceptance criteria
- No conflicting migrations exist in `database/migrations/`
- API contract changes are flagged for review
- Dependent services are identified

**Output:** Green light or a list of blockers to resolve first.

---

### Step 2 — Planner Agent Decomposes the Requirement

The Planner Agent reads the requirement and produces a **structured task manifest**:

```yaml
feature: task-priority-management
tasks:
  - id: DB-001
    agent: database
    title: Add priority enum + column to tasks table
    depends_on: []
    
  - id: BE-001
    agent: backend
    title: Add Priority enum and update Task entity
    depends_on: [DB-001]
    
  - id: BE-002
    agent: backend
    title: Update TaskService — priority CRUD + validation
    depends_on: [BE-001]
    
  - id: BE-003
    agent: backend
    title: Update TaskController — priority filter on list endpoint
    depends_on: [BE-002]
    
  - id: FE-001
    agent: frontend
    title: PriorityBadge component
    depends_on: [DB-001]   # needs to know enum values
    
  - id: FE-002
    agent: frontend
    title: Priority selector in TaskForm
    depends_on: [FE-001, BE-001]
    
  - id: FE-003
    agent: frontend
    title: Priority filter on TaskList page
    depends_on: [FE-002, BE-003]
    
  - id: TEST-001
    agent: test
    title: Unit tests — TaskService priority logic
    depends_on: [BE-002]
    
  - id: TEST-002
    agent: test
    title: Integration tests — priority API endpoints
    depends_on: [BE-003]
    
  - id: TEST-003
    agent: test
    title: E2E test — priority filter flow
    depends_on: [FE-003]
```

The Planner also identifies **parallelism opportunities**:
- `FE-001` can start as soon as `DB-001` is done (enum values known)
- `BE-001` through `BE-003` and `FE-001` through `FE-003` can run on separate tracks

---

### Step 3 — Database Agent Executes First

**Why first?** Both backend and frontend depend on knowing the exact schema shape.

**Database Agent produces:**
- `database/migrations/V{next}__add_priority_to_tasks.sql`
- Updated `database/schema.md` documentation
- Rollback notes (Flyway doesn't auto-rollback; agent documents manual steps)

**Example migration:**
```sql
-- V4__add_priority_to_tasks.sql
CREATE TYPE task_priority AS ENUM ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL');

ALTER TABLE tasks
  ADD COLUMN priority task_priority NOT NULL DEFAULT 'MEDIUM';

CREATE INDEX idx_tasks_priority ON tasks(priority);
```

---

### Step 4 — Backend Agent and Frontend Agent Work in Parallel

Once the schema is committed to the working branch, both agents start simultaneously.

**Backend Agent track (BE-001 → BE-002 → BE-003):**
1. `Priority.java` enum mirroring the DB type
2. `Task.java` entity updated with `@Enumerated` field
3. `TaskService.java` — priority validation, default assignment
4. `TaskController.java` — `?priority=HIGH` filter parameter
5. `TaskRepository.java` — derived query method
6. OpenAPI spec updated

**Frontend Agent track (FE-001 → FE-002 → FE-003):**
1. `PriorityBadge.tsx` — color-coded badge component
2. `TaskForm.tsx` updated with priority `<select>`
3. `TaskList.tsx` updated with priority filter UI
4. `taskApi.ts` — priority param added to list query
5. TypeScript types updated

**Coordination point:** Frontend agent reads the OpenAPI spec produced by the backend agent to stay in sync on field names and enum values.

---

### Step 5 — Test Agent Creates the Test Suite

Runs after both backend and frontend are complete.

**Test Agent produces:**

| Test Type | File | What It Tests |
|-----------|------|---------------|
| Unit | `TaskServiceTest.java` | Priority validation, default assignment logic |
| Unit | `PriorityBadge.test.tsx` | Badge renders correct color per priority |
| Integration | `TaskControllerIT.java` | Filter endpoint with Testcontainers + real PostgreSQL |
| E2E | `priority-filter.spec.ts` | Full browser flow via Playwright |

---

### Step 6 — Post-Implementation Hook Fires

Automated checks before human review:
- `mvn test` — all Java tests pass
- `npm run test` — all frontend tests pass
- Coverage report — must be ≥ 80%
- `mvn verify -Pintegration-tests` — Testcontainers suite passes
- Any failures block the next steps

---

### Step 7 — Code Review Agent Inspects Quality

**Code Review Agent checks:**
- Spring best practices (no business logic in controllers, no `@Autowired` on fields)
- Entity design (no bidirectional cascades without justification)
- N+1 query risks (missing `@EntityGraph` or `JOIN FETCH`)
- React patterns (hooks usage, prop drilling, missing keys)
- Naming consistency (DB column → Java field → JSON field → TypeScript type)
- Missing error handling paths
- Log statement quality (no sensitive data logged)

**Output:** Inline comments written to a `REVIEW.md` in the PR, with MUST-FIX vs SUGGESTION labels.

---

### Step 8 — Security Agent Scans for Vulnerabilities

**Security Agent checks:**
- SQL injection risk (JPQL vs native query safety)
- Authorization: does the priority filter respect project membership?
- Mass assignment: is `priority` in the `@RequestBody` validated with proper annotations?
- Dependency CVEs (runs `mvn dependency-check`)
- Sensitive data exposure in API responses
- OWASP Top 10 checklist specific to changed endpoints

**Output:** Security findings appended to `REVIEW.md` with CRITICAL / HIGH / MEDIUM / LOW severity.

---

### Step 9 — DevOps Agent Updates Infrastructure

**DevOps Agent produces or updates:**
- `docker-compose.yml` — no changes needed for this feature (column-only change)
- `.github/workflows/ci.yml` — confirms test matrix covers new integration test class
- `Dockerfile` — checks if new dependency was added to `pom.xml` (invalidates layer cache)
- Environment variable documentation — any new config keys added

---

### Step 10 — Before-Commit Hook Fires

Final automated gate before committing:
- `mvn spotless:check` — Java formatting
- `npm run lint` — ESLint + Prettier
- `npm run type-check` — TypeScript strict mode
- Conventional commit message enforced
- Migration file naming validated (`V{n}__snake_case_description.sql`)

---

### Step 11 — Before-PR Hook Produces the PR Package

The hook auto-generates:
```markdown
## PR: feat(tasks): add priority management

### What changed
- Added `priority` enum field to tasks (LOW/MEDIUM/HIGH/CRITICAL)
- New filter: `GET /api/tasks?priority=HIGH`
- PriorityBadge component with color coding
- Priority selector in TaskForm

### Migration
V4__add_priority_to_tasks.sql — adds enum type + column with DEFAULT 'MEDIUM'
Backward compatible: all existing tasks become MEDIUM.

### Test coverage
- 12 new unit tests
- 3 new integration tests (Testcontainers)
- 1 new E2E test (Playwright)
- Coverage: 84% (was 82%)

### Security review
No findings.

### How to test locally
1. Run `flyway migrate`
2. Start backend: `mvn spring-boot:run`
3. Start frontend: `npm run dev`
4. Navigate to any project → filter tasks by priority
```

---

## Parallel Execution Timeline

```
Time →    T0      T1      T2      T3      T4      T5      T6
          
Planner   [Plan]
Database          [DB-001]
Backend                   [BE-001→BE-002→BE-003]
Frontend                  [FE-001→FE-002→FE-003]
Tests                                     [TEST-001,002,003]
Review                                              [Review]
Security                                            [Scan]
DevOps                                                      [CI]
Hooks     [Pre]                   [Post]            [Commit][PR]
```

Backend and frontend work in parallel after the schema is set, saving significant wall-clock time versus a sequential workflow.
