# Hook: post-implementation

**Trigger:** Fires after all implementation agents (Database, Backend, Frontend) have completed their tasks and the Test Agent has produced the test suite.

**Purpose:** Verify that the implementation is actually correct before investing time in code review and security scanning. Catch broken builds, failing tests, and coverage gaps here — not after human review.

---

## When This Hook Runs

```
Backend Agent + Frontend Agent complete
                │
                ▼
          Test Agent completes
                │
                ▼
>>> post-implementation hook <<<   ← YOU ARE HERE
                │
            PASS │ FAIL
                 │    │
                 ▼    ▼
          Code Review  Fix & Re-run
```

---

## Automated Checks

Run each check in sequence. All checks must pass before the pipeline advances.

### Check 1 — Backend Build

```bash
cd backend
mvn clean compile -q

# Expected: BUILD SUCCESS
# Failure: compilation errors must be fixed by Backend Agent before proceeding
```

**On failure:**
```
⛔ POST-IMPLEMENTATION BLOCKED: Backend build failure

Error in: TaskService.java:87
  error: cannot find symbol: Priority.URGENT

The Backend Agent introduced a reference to Priority.URGENT which does not
exist in the Priority enum. The Database Agent's migration only defines:
LOW, MEDIUM, HIGH, CRITICAL

Fix required: Either add URGENT to the Priority enum and migration,
or remove the reference from TaskService.java.
```

---

### Check 2 — Frontend Type Check

```bash
cd frontend
npm run type-check    # runs: tsc --noEmit

# Expected: 0 errors
# Failure: type errors must be fixed by Frontend Agent
```

**On failure:**
```
⛔ POST-IMPLEMENTATION BLOCKED: TypeScript type errors

frontend/src/features/tasks/TaskForm.tsx:45:12
  Type error: Property 'urgency' does not exist on type 'CreateTaskRequest'.
  Did you mean 'priority'?

Fix required: Frontend Agent to correct field name to match the API contract
in openapi-delta.yaml.
```

---

### Check 3 — Unit Test Suite

```bash
# Backend unit tests (fast — no containers)
cd backend
mvn test -pl . -Dtest="**/*Test.java" -q

# Frontend unit tests
cd frontend
npm run test -- --run

# Expected: all tests pass
```

**On failure:**
```
⛔ POST-IMPLEMENTATION BLOCKED: Unit test failures

Backend:
  TaskServiceTest > createTask_withNullPriority_defaultsToMedium FAILED
  Expected: Priority.MEDIUM
  Actual:   null

  Root cause: TaskService.createTask() does not apply the MEDIUM default.
  The default is set on the entity field but the service overwrites it
  with request.priority() without null-checking.

Fix required: Backend Agent to add null check in TaskService.createTask()
```

---

### Check 4 — Integration Tests

```bash
cd backend
mvn verify -Pfailsafe -q    # Runs *IT.java classes with Testcontainers

# Expected: all integration tests pass
# Note: this step starts a PostgreSQL container — may take 30-60 seconds
```

**On failure:**
```
⛔ POST-IMPLEMENTATION BLOCKED: Integration test failure

TaskControllerIT > GET_tasks_withPriorityFilter_returnsFilteredResults FAILED

Response status: 500 Internal Server Error
Response body: {"error":"INTERNAL_SERVER_ERROR","message":"..."}

Stack trace in logs:
  org.springframework.dao.InvalidDataAccessApiUsageException:
  Parameter value [HIGH] did not match expected type [task_priority (n/a)]

Root cause: The JPQL query in TaskRepository uses an incorrect parameter binding
for the PostgreSQL enum type. The @Enumerated(EnumType.STRING) annotation is
present but the native query needs explicit casting.

Fix required: Database Agent to verify enum type compatibility with Spring Data JPA,
or Backend Agent to adjust the repository query.
```

---

### Check 5 — Code Coverage Gate

```bash
# Backend coverage
cd backend
mvn jacoco:report -q
# Parse target/site/jacoco/jacoco.csv for line coverage

# Frontend coverage
cd frontend
npm run test -- --run --coverage
# Parse coverage/coverage-summary.json for line coverage
```

**Coverage thresholds:**

| Layer | Minimum |
|-------|---------|
| Backend: Service classes | 90% |
| Backend: Controller classes | 80% |
| Frontend: Components | 75% |
| Frontend: Hooks | 80% |
| Overall line coverage | 80% |

**On failure:**
```
⛔ POST-IMPLEMENTATION BLOCKED: Coverage below threshold

Backend:
  TaskService.java: 72% line coverage (required: 90%)
  
  Uncovered lines:
    - Line 89: priority filter returns empty list (no test for empty result)
    - Line 112: assignee not found path in createTask
    - Lines 134-138: updateTask method has zero coverage (no tests written)

Fix required: Test Agent to add:
  1. Test for empty filtered result
  2. Test for assignee not found
  3. Tests for updateTask method
```

---

### Check 6 — Linting

```bash
# Java code style (Checkstyle or Spotless)
cd backend
mvn spotless:check -q

# Frontend linting
cd frontend
npm run lint -- --max-warnings 0
```

**On failure:**
```
⚠️  POST-IMPLEMENTATION WARNING: Linting issues found
(does not block pipeline — flagged for Code Review Agent)

Backend:
  TaskController.java:23 - Method 'getTasks' exceeds 40 lines (47 lines)

Frontend:
  TaskForm.tsx:67 - Unexpected console.log statement
  PriorityBadge.tsx:12 - Missing prop validation for 'size' (TypeScript 'strict')

Code Review Agent will include these as SHOULD-FIX items.
```

Linting failures are warnings at this stage — they become `SHOULD-FIX` items in the Code Review report, not blockers.

---

## Post-Implementation Report

On all checks passing, write to `.claude/workspace/post-implementation-report.md`:

```markdown
# Post-Implementation Report
Timestamp: {ISO datetime}
Feature: task-priority-management

## Build Checks
- [x] Backend compilation: PASS (0 errors, 0 warnings)
- [x] TypeScript type check: PASS (0 errors)

## Test Results
- [x] Backend unit tests: PASS (23 tests, 0 failed, 0 skipped)
- [x] Frontend unit tests: PASS (18 tests, 0 failed)
- [x] Integration tests: PASS (7 tests, 0 failed)

## Coverage
- [x] TaskService.java: 91% (threshold: 90%) ✓
- [x] TaskController.java: 84% (threshold: 80%) ✓
- [x] PriorityBadge.tsx: 100% ✓
- [x] useTasks.ts: 87% (threshold: 80%) ✓
- [x] Overall: 84% (threshold: 80%) ✓

## Linting (informational)
- Backend: 0 issues
- Frontend: 1 warning (console.log in TaskForm.tsx:67)

## Cleared to proceed
→ Code Review Agent
```

---

## Failure Recovery

When a check fails, the orchestrator:

1. Identifies which agent produced the failing code
2. Re-activates only that agent with the specific failure context
3. The agent produces a fix
4. Re-run only the failed check (not the full suite)
5. If all checks now pass, update the report and proceed

Maximum re-try cycles: **3 per check**. If a check fails 3 times, escalate to the developer with full diagnostic output.
