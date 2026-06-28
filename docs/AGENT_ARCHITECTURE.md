# Agent Architecture

## Design Philosophy

The agent system is built on three principles:

1. **Single Responsibility** — Each agent knows one domain deeply and nothing else. The backend agent does not touch migration files. The security agent does not write business logic.

2. **Explicit Contracts** — Agents communicate through files and structured manifests, not conversational context. This makes the workflow auditable and reproducible.

3. **Quality Gates Over Trust** — No agent's output is trusted implicitly. Hooks and the review agents exist to catch mistakes regardless of which agent made them.

---

## Agent Taxonomy

```mermaid
graph TD
    ORCH[🧠 Claude Code\nOrchestrator] --> PLAN[📋 Planner Agent]
    
    PLAN --> |task manifest| DB[🗄️ Database Agent]
    PLAN --> |task manifest| BE[⚙️ Backend Agent]
    PLAN --> |task manifest| FE[🎨 Frontend Agent]
    PLAN --> |task manifest| TEST[🧪 Test Agent]
    PLAN --> |task manifest| CR[🔍 Code Review Agent]
    PLAN --> |task manifest| SEC[🔒 Security Agent]
    PLAN --> |task manifest| DEV[🚀 DevOps Agent]
    
    DB --> |schema files| BE
    DB --> |enum values| FE
    BE --> |OpenAPI spec| FE
    BE --> |source code| TEST
    FE --> |source code| TEST
    BE --> |source code| CR
    FE --> |source code| CR
    BE --> |source code| SEC
    CR --> |review output| DEV
    SEC --> |security output| DEV
    
    style ORCH fill:#2C3E50,color:#fff
    style PLAN fill:#8E44AD,color:#fff
```

---

## Agent Definitions

### Orchestrator (Claude Code itself)

**Role:** Top-level coordinator. Reads `AGENTS.md` on every task start.

**Responsibilities:**
- Activate the correct agent for each task
- Manage execution order based on dependency graph
- Surface blockers and ask for human input when ambiguous
- Maintain the task manifest state throughout the workflow

**Does NOT:**
- Write application code directly
- Make architectural decisions without the planner agent
- Skip hooks even when asked to move faster

---

### Planner Agent

**Inputs:** Raw requirement from developer  
**Outputs:** Structured task manifest (YAML), dependency graph, parallelism map  
**Skills used:** None — operates on requirement text only  

**Decision logic:**
- If schema change is needed → Database Agent is always first
- If both API and UI change → Backend and Frontend can parallelize
- If only documentation → skip Database, Backend, Frontend agents
- If security-sensitive feature (auth, payments, PII) → Security Agent gets priority scheduling

**Escalates to human when:**
- Requirement contradicts an existing architectural decision
- Two valid interpretations exist with meaningfully different cost
- Requirement touches multi-tenant data isolation

---

### Database Agent

**Inputs:** Task manifest DB tasks, current schema docs  
**Outputs:** Flyway migration SQL files, updated schema documentation  
**Skills used:** `sql.md`

**Standards enforced:**
- Every migration must be forward-only (no destructive changes without explicit approval)
- Migration filename: `V{n}__{snake_case_description}.sql`
- Every new column gets a comment: `COMMENT ON COLUMN table.col IS '...'`
- Indexes added for every foreign key and frequently-filtered column
- Enum types preferred over VARCHAR with check constraints for controlled vocabularies

**Refuses to:**
- DROP columns or tables without explicit human confirmation
- Run raw `UPDATE` statements in migration files (data migrations are separate files)
- Create tables without primary keys

---

### Backend Agent

**Inputs:** Task manifest BE tasks, migration files, existing source tree  
**Outputs:** Java source files, updated OpenAPI spec  
**Skills used:** `java-spring.md`, `security.md` (for auth checks)

**Layer responsibilities:**

| Layer | Agent creates |
|-------|--------------|
| Entity | `@Entity` class, field mapping, validation annotations |
| Repository | `JpaRepository` interface, custom JPQL if needed |
| Service | Business logic, transaction boundaries, event publishing |
| Controller | `@RestController`, request/response DTOs, `@PreAuthorize` |
| DTO | Request/Response record classes, MapStruct mappers |
| Exception | Feature-specific exception classes if needed |

**Standards enforced:**
- No `@Autowired` on fields — constructor injection only
- No business logic in controllers
- Every `@Transactional` method documented with its isolation level rationale
- Every public API method has JavaDoc
- `@PreAuthorize` on every controller method that touches user data

---

### Frontend Agent

**Inputs:** Task manifest FE tasks, OpenAPI spec from backend agent, existing component library  
**Outputs:** React/TypeScript source files  
**Skills used:** `react.md`

**Layer responsibilities:**

| Layer | Agent creates |
|-------|--------------|
| Types | TypeScript interfaces mirroring API DTOs |
| API client | React Query hooks + fetch functions |
| Components | Presentational components (no API calls inside) |
| Pages | Container components (orchestrate data + presentational) |
| Tests | Vitest unit tests for components |

**Standards enforced:**
- No direct `fetch` calls in components — always through React Query hooks
- Every component gets a `.test.tsx` file
- No `any` TypeScript type without a comment explaining why
- Tailwind only — no inline styles
- Accessible: every interactive element has `aria-label` or visible label

---

### Test Agent

**Inputs:** All source files from backend + frontend agents  
**Outputs:** Test files, coverage report  
**Skills used:** `testing.md`, `java-spring.md`, `react.md`

**Test pyramid produced:**

```
         /\
        /E2E\          ← Playwright: 1-3 critical user journeys
       /------\
      / Integ  \       ← Testcontainers: every API endpoint
     /----------\
    /    Unit    \     ← JUnit/Vitest: every service method, every component
   /--------------\
```

**Coverage requirements:**
- Service layer: 90% minimum
- Controller layer: 80% minimum
- Repository layer: covered by integration tests
- Frontend components: 75% minimum

---

### Code Review Agent

**Inputs:** All files changed in the current feature branch  
**Outputs:** `REVIEW.md` with labeled findings  
**Skills used:** `java-spring.md`, `react.md`, `security.md`

**Finding labels:**
- `MUST-FIX` — Will cause bugs, security issues, or build failures
- `SHOULD-FIX` — Violates conventions or will cause problems at scale
- `SUGGESTION` — Improvement to readability or maintainability
- `QUESTION` — Agent is unsure; needs human clarification

**Never blocks on SUGGESTION or QUESTION.** Only MUST-FIX blocks the pipeline.

---

### Security Agent

**Inputs:** Changed source files, dependency manifests  
**Outputs:** Security section appended to `REVIEW.md`  
**Skills used:** `security.md`

**Scan categories:**

| Category | What It Checks |
|----------|---------------|
| Injection | JPQL parameter binding, no string concatenation in queries |
| Broken Auth | `@PreAuthorize` present, JWT claims validated |
| Sensitive Exposure | No passwords/secrets in logs or API responses |
| Mass Assignment | `@JsonIgnore` or explicit DTOs, no `@Entity` as `@RequestBody` |
| Dependency CVEs | `mvn dependency-check` output parsed |
| CORS | No wildcard `*` origins in production config |
| CSRF | Disabled only when stateless JWT is confirmed |

**Severity levels:** CRITICAL, HIGH, MEDIUM, LOW, INFO

CRITICAL and HIGH block the PR automatically.

---

### DevOps Agent

**Inputs:** All outputs from all previous agents  
**Outputs:** Updated Docker/CI files if needed  
**Skills used:** `docker.md`

**Checks performed:**
- Does `pom.xml` have new dependencies? → Confirm Docker layer cache is valid
- Does the feature need new environment variables? → Update `.env.example` and CI secrets docs
- Did the port or health-check path change? → Update `docker-compose.yml`
- Does CI matrix cover new test classes? → Update workflow file

**Produces:**
- `docker-compose.yml` (updated if needed)
- `.github/workflows/ci.yml` (updated if needed)
- `DEPLOYMENT_NOTES.md` — any manual steps needed for this release

---

## Agent Communication Protocol

Agents do not call each other directly. They communicate through the file system:

```
.claude/workspace/           ← Ephemeral working directory
  task-manifest.yaml         ← Planner writes, all agents read
  schema-changes.sql         ← Database agent writes, Backend reads
  openapi-delta.yaml         ← Backend writes, Frontend reads
  review-findings.md         ← Review + Security agents write
  deployment-notes.md        ← DevOps agent writes
```

This makes the workflow **reproducible**: you can re-run any agent in isolation by providing the same input files.

---

## Failure Modes and Recovery

| Failure | Recovery Strategy |
|---------|-----------------|
| Test coverage drops below threshold | Test Agent re-runs and adds missing tests before pipeline continues |
| Code Review Agent finds MUST-FIX | Backend/Frontend agent re-runs on that specific file only |
| Security Agent finds CRITICAL | Pipeline pauses; human must approve or fix before continuing |
| Database Agent migration conflicts with existing | Planner Agent re-sequences; human approval required |
| Ambiguous requirement | Planner Agent surfaces 2-3 interpretations; human picks one |

---

## Extending the System

To add a new agent:

1. Create `.claude/agents/{name}-agent.md` with role, inputs, outputs, skills, and standards
2. Add the agent to the dependency graph in `AGENTS.md`
3. Define what files it reads from and writes to in `.claude/workspace/`
4. Add a hook trigger if it needs to fire at a specific pipeline stage
5. Document it in this file

The system is designed so adding an agent never requires modifying existing agents.
