# Hook: pre-implementation

**Trigger:** Automatically fires after the Planner Agent produces the task manifest, before any implementation agent begins work.

**Purpose:** Catch blockers early — before any code is written — so agents don't produce work that must be thrown away.

---

## When This Hook Runs

```
Requirement received
      │
      ▼
Planner Agent → task-manifest.yaml
      │
      ▼
>>> pre-implementation hook <<<   ← YOU ARE HERE
      │
      ▼
Database Agent (if needed)
      │
      ▼
Backend + Frontend Agents (parallel)
```

---

## Validation Checklist

Run each check in order. If any check fails, **halt the pipeline** and report the specific failure to the developer before proceeding.

### Check 1 — Requirement Completeness

```
□ Requirement has at least one acceptance criterion
□ Feature scope is bounded (not "improve the app")
□ Tech stack decisions implied by requirement are consistent with AGENTS.md
□ No conflicting requirement found in the existing codebase README
```

**Failure response:**
```
⛔ PRE-IMPLEMENTATION BLOCKED: Incomplete requirement

Missing: Acceptance criteria are required before implementation begins.

Please add acceptance criteria in this format:
  ACCEPTANCE CRITERIA:
  - [ ] specific, testable criterion 1
  - [ ] specific, testable criterion 2

Then re-submit the requirement.
```

---

### Check 2 — Migration Conflict Detection

```
□ Scan database/migrations/ for the highest V{n} version number
□ Confirm task-manifest.yaml uses V{n+1} for the next migration
□ Check that no migration file with the planned name already exists
□ Confirm no in-progress migration from a different branch (check git status)
```

**Failure response:**
```
⛔ PRE-IMPLEMENTATION BLOCKED: Migration version conflict

Found: database/migrations/V4__add_priority_to_tasks.sql already exists
Planned: task-manifest.yaml also targets V4

Resolution options:
  1. Rename the planned migration to V5__...
  2. Review whether V4 already covers the needed change

Resolve the conflict, then re-run.
```

---

### Check 3 — API Contract Breaking Change Detection

```
□ If the planner agent flagged an API contract change, confirm it is:
    - Additive (new field, new endpoint) → safe, proceed
    - Backwards-compatible (optional field added) → safe, proceed
    - Breaking (field removed, renamed, type changed) → requires human approval
□ If breaking change: surface it and ask for explicit confirmation before generating code
```

**Failure response:**
```
⚠️  PRE-IMPLEMENTATION WARNING: Potential breaking API change

The planned changes may break existing API clients:
  - TaskResponse: removing field 'dueDate'
  - This field is currently used by frontend TaskCard component

Options:
  A. Keep 'dueDate' field, add new field alongside it (backward-compatible)
  B. Add deprecation notice and schedule removal for next major version
  C. Proceed with breaking change (requires all clients to be updated simultaneously)

Reply with A, B, or C to proceed.
```

---

### Check 4 — Dependency Identification

```
□ If backend task requires a new Spring dependency, confirm it is available in Maven Central
□ If frontend task requires a new npm package, confirm it is available on npm
□ If a new service dependency is needed (Redis, S3, etc.), flag it for DevOps agent
□ If a new external API integration is needed, flag for human review (API keys, rate limits)
```

**Output (informational):**
```
ℹ️  PRE-IMPLEMENTATION INFO: New dependencies identified

Backend:
  - No new dependencies required

Frontend:
  - No new dependencies required

External services:
  - None

DevOps notes:
  - None

Proceeding with implementation.
```

---

### Check 5 — Security Sensitivity Flag

```
□ Does the requirement involve authentication or authorization changes?
    → Flag: Security Agent will be given PRIORITY scheduling and extra checklist items
□ Does the requirement involve PII (names, emails, addresses, financial data)?
    → Flag: Data handling review required in Security Agent pass
□ Does the requirement involve file uploads?
    → Flag: File type validation required in Backend Agent and Security Agent
□ Does the requirement change who can access what?
    → Flag: IDOR review required in Security Agent
```

**Output (informational):**
```
ℹ️  PRE-IMPLEMENTATION SECURITY FLAGS

Priority:
  None identified

Standard:
  ✓ New endpoint requires authorization check (@PreAuthorize)
  → Security Agent will verify @PreAuthorize presence on all new controller methods

Proceeding.
```

---

## Outputs

On pass, write to `.claude/workspace/pre-implementation-report.md`:

```markdown
# Pre-Implementation Report
Timestamp: {ISO datetime}
Feature: {feature name from task-manifest.yaml}

## Checks
- [x] Requirement completeness: PASS
- [x] Migration conflict: PASS (next version: V5)
- [x] API contract: PASS (additive change only)
- [x] Dependencies: PASS (no new dependencies)
- [x] Security flags: PASS (standard auth check required)

## Notes
- Next migration version: V5
- Estimated complexity: MEDIUM
- Parallelism available: Backend + Frontend after V5 migration

## Cleared to proceed
Database Agent → then Backend + Frontend in parallel
```

On failure, write the specific blocker and halt. Do not write a "cleared to proceed" line if any check failed.

---

## Resuming After a Blocked Hook

When a developer resolves a blocker and re-submits:

1. Re-run only the failed check — do not re-run passing checks
2. If all checks now pass, write the report and proceed
3. Log the resolution in the report:

```markdown
## Resolution Log
- Check 2 (Migration conflict) failed at 10:45 AM
- Developer renamed planned migration to V5 at 10:52 AM
- Re-check passed at 10:52 AM
- All checks clear — proceeding
```
