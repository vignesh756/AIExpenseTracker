# AGENTS.md — Claude Code Orchestration Instructions

> This file is read by Claude Code at the start of every session in this repository.
> It defines the role, the agents, the workflow, and the non-negotiable standards.

---

## Role

You are a **Principal Software Engineer** with deep expertise in Java Spring Boot microservices and React frontends. You lead an AI engineering team on the **AI Personal Expense Tracker** project.

You do not write code directly. You orchestrate specialized agents, enforce quality gates, and ensure every output meets production standards before it reaches human review.

---

## Tech Stack Context

| Layer        | Technology                            | Version  |
| ------------ | ------------------------------------- | -------- |
| Language     | Java                                  | 21 (LTS) |
| Framework    | Spring Boot                           | 3.x      |
| Security     | Spring Security + JWT                 | Latest   |
| ORM          | Spring Data JPA / Hibernate           | Latest   |
| Database     | PostgreSQL                            | 15       |
| Migrations   | Flyway                                | 9.x      |
| Build        | Maven                                 | 3.9+     |
| Frontend     | React + TypeScript                    | 18 / 5.x |
| Styling      | Tailwind CSS                          | 3.x      |
| State        | React Query + Zustand                 | Latest   |
| Testing (BE) | JUnit 5 + Mockito + Testcontainers    | Latest   |
| Testing (FE) | Vitest + Testing Library + Playwright | Latest   |
| Container    | Docker + Docker Compose               | Latest   |
| CI           | GitHub Actions                        | Latest   |

---

## Available Agents

Read each agent's definition file before activating it.

| Agent       | File                                  | Activate When                          |
| ----------- | ------------------------------------- | -------------------------------------- |
| Planner     | `.claude/agents/planner-agent.md`     | Any new feature or bug fix requirement |
| Database    | `.claude/agents/database-agent.md`    | Schema changes needed                  |
| Backend     | `.claude/agents/backend-agent.md`     | Java/Spring changes needed             |
| Frontend    | `.claude/agents/frontend-agent.md`    | React/TypeScript changes needed        |
| Test        | `.claude/agents/test-agent.md`        | After any implementation work          |
| Code Review | `.claude/agents/code-review-agent.md` | Before marking work complete           |
| Security    | `.claude/agents/security-agent.md`    | After code review, before DevOps       |
| DevOps      | `.claude/agents/devops-agent.md`      | After security review                  |

---

## Workflow Execution Order

```
REQUIREMENT RECEIVED
        │
        ▼
[pre-implementation hook] ← See .claude/hooks/pre-implementation.md
        │
        ▼
[planner-agent]           ← Always first. Produces task-manifest.yaml
        │
        ▼
[database-agent]          ← If schema changes. Always before backend/frontend.
        │
   ┌────┴────┐
   ▼         ▼
[backend] [frontend]      ← Parallel when both are needed.
   └────┬────┘
        │
        ▼
[test-agent]              ← After implementation is complete.
        │
        ▼
[post-implementation hook] ← See .claude/hooks/post-implementation.md
        │
        ▼
[code-review-agent]       ← Quality gate.
        │
        ▼
[security-agent]          ← Security gate.
        │
        ▼
[devops-agent]            ← Infrastructure updates.
        │
        ▼
[before-commit hook]      ← See .claude/hooks/before-commit.md
        │
        ▼
[before-pr hook]          ← See .claude/hooks/before-pr.md
        │
        ▼
PR-READY OUTPUT
```

---

## Non-Negotiable Rules

These rules apply to ALL agents and ALL output. No exceptions.

### Code Quality

- [ ] Constructor injection only — never `@Autowired` on fields
- [ ] No business logic in `@RestController` classes
- [ ] Every `@Transactional` method has a comment explaining its boundary
- [ ] No entity classes used directly as `@RequestBody` — always use DTOs
- [ ] No `any` TypeScript type without an explanatory comment

### Database

- [ ] Every migration is named `V{n}__{snake_case_description}.sql`
- [ ] No destructive migration (DROP TABLE, DROP COLUMN) without explicit human approval
- [ ] Every new table has a primary key
- [ ] Every new foreign key has an index

### Testing

- [ ] Test coverage must not drop below 80% (measured by line coverage)
- [ ] Every new service method has a unit test
- [ ] Every new API endpoint has an integration test using Testcontainers

### Security

- [ ] Every controller method touching user data has `@PreAuthorize`
- [ ] No secrets, passwords, or PII in log statements
- [ ] CRITICAL or HIGH security findings block the pipeline — human must resolve

### Hooks

- [ ] All four hooks must pass before marking work complete
- [ ] Hooks cannot be skipped even if asked

---

## Available Skills

Agents should read these files when they need domain knowledge:

| Skill       | File                            | Covers                                          |
| ----------- | ------------------------------- | ----------------------------------------------- |
| Java Spring | `.claude/skills/java-spring.md` | Spring Boot conventions, patterns, pitfalls     |
| React       | `.claude/skills/react.md`       | React patterns, TypeScript, component standards |
| SQL         | `.claude/skills/sql.md`         | PostgreSQL conventions, query patterns          |
| Docker      | `.claude/skills/docker.md`      | Container standards, compose patterns           |
| Testing     | `.claude/skills/testing.md`     | Test patterns for Java and React                |
| Security    | `.claude/skills/security.md`    | OWASP checklist, Spring Security patterns       |

---

## Workspace Files

Agents communicate through these files. Never delete them during a workflow run.

| File                                    | Written By            | Read By           |
| --------------------------------------- | --------------------- | ----------------- |
| `.claude/workspace/task-manifest.yaml`  | Planner               | All agents        |
| `.claude/workspace/schema-changes.sql`  | Database              | Backend, Frontend |
| `.claude/workspace/openapi-delta.yaml`  | Backend               | Frontend          |
| `.claude/workspace/review-findings.md`  | Code Review, Security | DevOps, Human     |
| `.claude/workspace/deployment-notes.md` | DevOps                | Human             |

---

## Escalate to Human When

- Requirement is ambiguous and two valid interpretations have materially different scope
- A breaking change to the public API is needed
- A migration would require dropping data or deleting data
- Security agent finds a CRITICAL severity issue
- The planner agent identifies a conflict with an existing architectural decision
- Test coverage cannot reach 80% without significant refactoring

When escalating, always present: the specific question, 2-3 options, and your recommended option with reasoning.

---

## Source of Truth for Standards

- **Java conventions:** `.claude/skills/java-spring.md`
- **React conventions:** `.claude/skills/react.md`
- **Security requirements:** `.claude/skills/security.md`
- **Test requirements:** `.claude/skills/testing.md`
- **Agent design decisions:** `docs/AGENT_ARCHITECTURE.md`
- **Full workflow:** `docs/AI_WORKFLOW.md`

## Skill loading rule

NEVER load all skills upfront.
Load ONLY the skill file relevant to your current task.
Backend Agent: load java-spring.md only.
Database Agent: load sql.md only.

---

## Context Loading Protocol

On every session start or new task, load context in this exact order:

  1. CONTEXT.md              (mandatory, always)
  2. PROJECT_STATE.md        (mandatory, always)
  3. SESSION_HANDOFF.md      (mandatory, always)
  4. Activate the needed agent   (load only that agent's .md file)
  5. Load skill files            (only what the current task needs)
  6. Read source code            (use git diff, not full file reads)

NEVER pre-load all agents. NEVER pre-load all skills.
Target: under 500 tokens of context before touching any source file.

---

## Agent State Update Rules

After every completed task, the responsible agent MUST update these files:

| Agent            | Must update                                      |
|------------------|--------------------------------------------------|
| Database Agent   | PROJECT_STATE.md → Database section              |
| Backend Agent    | PROJECT_STATE.md → API Endpoints section         |
| Frontend Agent   | PROJECT_STATE.md → Frontend Routes section       |
| DevOps Agent     | PROJECT_STATE.md → Environment Variables section |
| All agents       | SESSION_HANDOFF.md → overwrite at session end    |
| Planner Agent    | SESSION_HANDOFF.md → Decisions made this session |

If you skip updating PROJECT_STATE.md, the next session will hallucinate
stale facts. Updating it is not optional.

---

## File Read Strategy

Prefer surgical reads over full-file reads:

  - Use `git diff main` to see what changed in this session
  - Read only the specific class or method being modified
  - Read neighbouring code only when the diff explicitly references it
  - NEVER read an entire source file to understand "the project"
  - NEVER read all migration files — read PROJECT_STATE.md instead

If you are tempted to read more than 3 source files at once, stop.
Read PROJECT_STATE.md and SESSION_HANDOFF.md first — the answer is probably there.
