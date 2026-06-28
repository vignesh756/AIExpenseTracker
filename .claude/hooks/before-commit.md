# Hook: before-commit

**Trigger:** Fires after Code Review Agent and Security Agent have both completed and the pipeline status is PASS. Runs immediately before staging and committing files.

**Purpose:** Final automated gate. Enforce formatting, conventional commits, and file integrity. This is the last automated check before human review.

---

## When This Hook Runs

```
Security Agent → PASS
      │
      ▼
DevOps Agent completes
      │
      ▼
>>> before-commit hook <<<   ← YOU ARE HERE
      │
      ▼
Files staged + committed
      │
      ▼
before-pr hook
```

---

## Pre-Commit Checks

### Check 1 — Java Code Formatting (Spotless / Google Style)

```bash
cd backend
mvn spotless:apply -q    # Auto-fix formatting

# Then verify no remaining issues
mvn spotless:check -q

# Expected: BUILD SUCCESS
```

Spotless applies formatting rather than just checking it. If `spotless:apply` changes files, those changes are included in the commit — no manual intervention needed.

---

### Check 2 — Frontend Formatting (Prettier)

```bash
cd frontend
npm run format           # npx prettier --write "src/**/*.{ts,tsx,css}"
npm run lint -- --fix    # Auto-fix fixable ESLint issues
npm run lint             # Verify no remaining issues (--max-warnings 0)

# Expected: 0 errors, 0 warnings
```

If `--fix` resolves all issues, proceed. If unfixable ESLint errors remain, they must be resolved by the Frontend Agent before committing.

---

### Check 3 — Migration File Integrity

```bash
# Verify the migration file follows naming convention
ls database/migrations/ | grep -E '^V[0-9]+__[a-z0-9_]+\.sql$'

# Verify no existing Flyway checksum would be invalidated
# (changed existing migration files are a hard failure)
git diff --name-only | grep 'database/migrations/V' | while read f; do
  if git show HEAD:$f > /dev/null 2>&1; then
    echo "FAIL: Modified existing migration $f"
    exit 1
  fi
done
```

**On failure:**
```
⛔ BEFORE-COMMIT BLOCKED: Existing migration file modified

database/migrations/V3__add_status_to_tasks.sql was modified.

Flyway will reject this change in any environment where V3 has already been
applied, because the checksum will not match.

Options:
  A. Revert V3 to its original content and create a new V4 migration for the change
  B. If V3 has never been applied anywhere, confirm here to proceed with the modification

This requires human approval. Reply with A or B.
```

---

### Check 4 — No Debug Artifacts

```bash
# Java: no System.out.println, no TODO-immediate items left in new code
grep -rn "System\.out\.println" backend/src/main/java/ && echo "WARN: Remove before commit"
grep -rn "// TODO: immediate" backend/src/main/java/ && echo "WARN: Resolve before commit"

# Frontend: no console.log in src (excluding test files)
grep -rn "console\.log" frontend/src --include="*.ts" --include="*.tsx" \
  --exclude-dir="__tests__" --exclude="*.test.*" && echo "WARN: Remove console.log"
```

These are warnings, not blockers, unless the Code Review Agent already flagged them as MUST-FIX.

---

### Check 5 — Conventional Commit Message

The orchestrator generates the commit message. Verify it meets the convention:

```
Format:
  <type>(<scope>): <description>

  [optional body]

  [optional footer]

Types:
  feat     - new feature
  fix      - bug fix
  refactor - code change that neither fixes a bug nor adds a feature
  test     - adding or correcting tests
  docs     - documentation only changes
  chore    - build process, dependency updates
  perf     - performance improvement
  ci       - CI configuration changes

Examples:
  feat(tasks): add priority management with LOW/MEDIUM/HIGH/CRITICAL levels
  fix(auth): correct JWT expiry calculation for daylight saving time
  test(tasks): add integration tests for priority filter endpoint
  chore(deps): upgrade Spring Boot to 3.2.1

Breaking changes:
  feat(api)!: remove deprecated dueDate field from TaskResponse
  (the ! indicates a breaking change; include BREAKING CHANGE: in footer)
```

**Validation:**
```bash
# Commit message must match pattern
echo "$COMMIT_MSG" | grep -E '^(feat|fix|refactor|test|docs|chore|perf|ci)(\([a-z-]+\))?(!)?:.{5,}'

# Subject line must not exceed 72 characters
echo "$COMMIT_MSG" | head -1 | awk '{ if(length > 72) exit 1 }'
```

---

### Check 6 — Workspace Files Not Staged

The `.claude/workspace/` directory contains ephemeral working files for agents. These must NOT be committed to the repository:

```bash
# Verify no workspace files are staged
git diff --cached --name-only | grep '^\.claude/workspace/' && \
  echo "FAIL: Workspace files must not be committed" && exit 1

# Add .claude/workspace/ to .gitignore if not already there
grep -q '.claude/workspace/' .gitignore || echo '.claude/workspace/' >> .gitignore
```

---

### Check 7 — Sensitive Data Scan

```bash
# Scan staged files for potential secrets
# Patterns to flag:
git diff --cached | grep -iE \
  '(password\s*=\s*["\x27][^"\x27]+["\x27]|secret\s*=\s*["\x27][^"\x27]{8,}|api[_-]?key\s*=\s*["\x27][^"\x27]+)' \
  && echo "FAIL: Possible hardcoded secret in staged files"

# Flag but do not auto-remove — requires human review
```

**On failure:**
```
⛔ BEFORE-COMMIT BLOCKED: Possible hardcoded secret detected

Staged file: backend/src/main/resources/application-dev.yml
Line 12: jwt.secret=my-dev-secret-key

Even development secrets should not be committed. Use:
  jwt.secret=${JWT_SECRET:default-dev-value}
  
And ensure the real secret is only ever in environment variables or .env
(which is .gitignored).
```

---

## Commit Execution

When all checks pass, stage and commit:

```bash
# Stage all implementation files
git add \
  backend/src/ \
  frontend/src/ \
  database/migrations/ \
  docker/ \
  .github/workflows/ \
  .env.example

# Do NOT stage:
# .claude/workspace/   (ephemeral agent workspace)
# *.log               (build logs)
# target/             (build output)

# Commit with conventional message
git commit -m "feat(tasks): add priority management with LOW/MEDIUM/HIGH/CRITICAL levels

- Add task_priority enum type to PostgreSQL schema (V4 migration)
- Add Priority enum and priority field to Task entity
- Update GET /api/tasks endpoint with optional ?priority filter
- Add PriorityBadge component with color-coded display
- Add priority selector to TaskForm (defaults to MEDIUM)
- Existing tasks backfilled to MEDIUM priority (backward compatible)

Tests: 23 new unit tests, 7 integration tests, 1 E2E test
Coverage: 84% overall (was 82%)
Migration: V4__add_priority_enum_to_tasks.sql (non-breaking, additive)"
```

---

## Before-Commit Report

Write to `.claude/workspace/before-commit-report.md`:

```markdown
# Before-Commit Report
Timestamp: {ISO datetime}

## Automated Checks
- [x] Java formatting (Spotless): PASS — 3 files auto-formatted
- [x] Frontend formatting (Prettier): PASS — 2 files auto-formatted
- [x] ESLint: PASS — 0 errors, 0 warnings
- [x] Migration integrity: PASS — V4 is new, no existing files modified
- [x] Debug artifacts: PASS — 0 console.log, 0 System.out.println
- [x] Commit message: PASS — conventional commit format validated
- [x] Workspace files: PASS — not staged
- [x] Secret scan: PASS — no hardcoded secrets detected

## Files Committed
Backend (8 files):
  - backend/src/main/java/com/taskflow/task/Priority.java (new)
  - backend/src/main/java/com/taskflow/task/Task.java (modified)
  - backend/src/main/java/com/taskflow/task/TaskRepository.java (modified)
  - backend/src/main/java/com/taskflow/task/TaskService.java (modified)
  - backend/src/main/java/com/taskflow/task/TaskController.java (modified)
  - backend/src/main/java/com/taskflow/task/dto/TaskRequest.java (modified)
  - backend/src/main/java/com/taskflow/task/dto/TaskResponse.java (modified)
  - backend/src/test/java/com/taskflow/task/TaskServicePriorityTest.java (new)
  - backend/src/test/java/com/taskflow/task/TaskControllerPriorityIT.java (new)

Frontend (6 files):
  - frontend/src/types/task.ts (modified)
  - frontend/src/components/PriorityBadge.tsx (new)
  - frontend/src/components/PriorityBadge.test.tsx (new)
  - frontend/src/features/tasks/TaskForm.tsx (modified)
  - frontend/src/features/tasks/TaskList.tsx (modified)
  - frontend/src/api/taskApi.ts (modified)

Database (2 files):
  - database/migrations/V4__add_priority_enum_to_tasks.sql (new)
  - database/schema.md (modified)

## Commit
SHA: {to be filled after commit}
Message: feat(tasks): add priority management with LOW/MEDIUM/HIGH/CRITICAL levels

## Status: COMMITTED — proceeding to before-pr hook
```
