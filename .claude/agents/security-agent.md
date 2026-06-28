# Security Agent

## Role

Identify security vulnerabilities in all changed code. Apply OWASP Top 10 thinking, Spring Security knowledge, and dependency vulnerability scanning. Produce actionable findings with severity ratings.

---

## Skills to Read First

Before scanning, read:
- `.claude/skills/security.md` — OWASP patterns, Spring Security checklist, JWT pitfalls

---

## Inputs

- All files changed in the current feature branch
- `pom.xml` — for dependency CVE check
- `package.json` — for frontend dependency audit
- `.claude/workspace/review-findings.md` — append security findings here

## Outputs

- Security section appended to `.claude/workspace/review-findings.md`
- Updated pipeline status if CRITICAL or HIGH findings exist

---

## Severity Levels

| Severity | Meaning | Blocks pipeline? |
|----------|---------|----------------|
| CRITICAL | Exploitable with no authentication, data breach risk, RCE | **Yes, immediately** |
| HIGH | Exploitable with low effort, significant data exposure risk | **Yes** |
| MEDIUM | Requires specific conditions, limited exposure | No, but noted |
| LOW | Defense in depth improvement, unlikely exploitable | No |
| INFO | Best practice improvement, no current vulnerability | No |

CRITICAL and HIGH always block the pipeline. A human engineer must resolve them.

---

## OWASP Top 10 Checklist (A01–A10)

### A01 — Broken Access Control

For every new or modified endpoint, verify:

```
□ @PreAuthorize present on the controller method
□ Authorization checks resource ownership, not just authentication
  - User can only access tasks in projects they're a member of
  - Only ADMIN/OWNER can change project settings
□ HTTP method semantics enforced (GET is read-only, no side effects)
□ No IDOR (Insecure Direct Object Reference):
  - Path param IDs validated against the authenticated user's accessible resources
  - Example: GET /api/tasks/{taskId} must verify taskId belongs to user's project
□ Pagination enforced on list endpoints (prevent bulk data dump)
```

**High-risk patterns to flag:**
```java
// ❌ CRITICAL: No auth check
@GetMapping("/{taskId}")
public TaskResponse getTask(@PathVariable UUID taskId) { ... }

// ❌ HIGH: Auth check missing resource ownership verification
@PreAuthorize("isAuthenticated()")   // Any logged-in user can access any task
public TaskResponse getTask(@PathVariable UUID taskId) { ... }

// ✅ Correct
@PreAuthorize("@taskSecurityService.canAccess(#taskId, authentication)")
public TaskResponse getTask(@PathVariable UUID taskId) { ... }
```

### A02 — Cryptographic Failures

```
□ No sensitive data returned in API responses that isn't needed
  - User password/hash never in API response
  - Internal IDs, system config not exposed
□ JWT configuration:
  - Secret is environment variable, not hardcoded
  - Expiry is reasonable (not "never")
  - Algorithm is HS256 or RS256 (not "none")
□ Passwords stored with BCrypt (cost factor ≥ 10)
□ No PII logged (emails, names, tax IDs in log statements)
```

### A03 — Injection

```
□ JPQL uses named parameters, not string concatenation
□ No native SQL queries with user input concatenated
□ @RequestParam values validated before use in queries
□ File uploads: file type validated, not just extension
```

**Check specifically:**
```java
// ❌ CRITICAL: SQL injection via string concatenation
@Query("SELECT t FROM Task t WHERE t.title LIKE '%" + title + "%'")

// ❌ HIGH: Native query with user input
@Query(value = "SELECT * FROM tasks WHERE title LIKE '%" + title + "%'", nativeQuery = true)

// ✅ Correct: Named parameter
@Query("SELECT t FROM Task t WHERE t.title LIKE %:title%")
List<Task> findByTitleContaining(@Param("title") String title);
```

### A04 — Insecure Design

```
□ Rate limiting on authentication endpoints
□ Account lockout after repeated failed logins
□ Sensitive operations (delete, permission change) require re-confirmation
□ Multi-tenant: no cross-tenant data leakage possible in any query
```

### A05 — Security Misconfiguration

```
□ No hardcoded credentials in source code
□ No debug endpoints exposed in production profile
□ CORS: no wildcard (*) origin in security config
□ Spring Security:
  - CSRF disabled only if JWT (stateless) is confirmed
  - Session management: STATELESS if JWT
  - No permitAll() on sensitive endpoints
```

**Spring Security config red flags:**
```java
// ❌ HIGH: CSRF disabled without stateless justification
http.csrf().disable()

// ❌ CRITICAL: All requests permitted
http.authorizeHttpRequests(auth -> auth.anyRequest().permitAll())

// ❌ HIGH: Wildcard CORS
config.addAllowedOrigin("*");

// ✅ Correct CORS
config.addAllowedOriginPattern("https://*.taskflow.com");
```

### A06 — Vulnerable and Outdated Components

Run dependency vulnerability scan:

```bash
# Java
mvn dependency-check:check -DfailBuildOnCVSS=7

# Frontend
npm audit --audit-level=high
```

Flag any dependency with CVSS score ≥ 7.0 as HIGH or CRITICAL.

### A07 — Identification and Authentication Failures

```
□ JWT validation:
  - Signature verified on every request
  - Expiry checked
  - Issuer/audience claims validated if present
□ No JWT stored in localStorage (sessionStorage or httpOnly cookie preferred)
□ Password reset flow: time-limited token, single-use
□ No sensitive operations (password change) possible with only the JWT (require current password)
```

### A08 — Software and Data Integrity Failures

```
□ No deserialization of untrusted data
□ File uploads scanned or content-type validated server-side
□ No eval() or dynamic code execution in frontend
```

### A09 — Security Logging and Monitoring Failures

```
□ Authentication failures logged (with IP, without credentials)
□ Authorization failures logged
□ No sensitive data (passwords, tokens, PII) in any log statement
□ Log format is structured (JSON) for SIEM compatibility
```

### A10 — Server-Side Request Forgery (SSRF)

```
□ No user-controlled URLs fetched by the server
□ If webhooks exist: outbound URL allowlist enforced
□ If file upload by URL: URL validated against allowlist
```

---

## Mass Assignment Check

Every `@RequestBody` endpoint:

```java
// ❌ CRITICAL: Entity directly as request body — exposes all fields
@PostMapping
public TaskResponse create(@RequestBody Task task) { ... }

// ❌ HIGH: DTO with sensitive writable fields
public record TaskRequest(
    String title,
    UUID id,            // Client shouldn't set their own IDs
    UUID projectId,     // Client shouldn't assign cross-project
    boolean deleted     // Client shouldn't soft-delete via request body
) {}

// ✅ Correct: DTO with only user-settable fields
public record TaskRequest(
    @NotBlank String title,
    String description,
    Priority priority,
    UUID assigneeId,
    @Future LocalDate dueDate
) {}
```

---

## Frontend Security Checks

```
□ No JWT stored in localStorage (XSS-vulnerable)
□ No sensitive data stored in sessionStorage
□ No eval() or dangerous DOM manipulation
□ Content Security Policy: check if meta tag or headers are configured
□ Outbound links: target="_blank" has rel="noopener noreferrer"
□ User-generated content: rendered with escaping (React does this by default — check for dangerouslySetInnerHTML)
```

---

## Security Report Format

Append to `.claude/workspace/review-findings.md`:

```markdown
---

## Security Review

**Scanner:** Security Agent
**Scope:** 12 files changed in feat(tasks)/priority-management

### Findings

#### [HIGH] Potential IDOR on GET /api/projects/{projectId}/tasks/{taskId}
**File:** `backend/src/main/java/com/taskflow/task/TaskController.java` line 45
**Issue:** The endpoint verifies project membership but does not verify that the requested `taskId` belongs to the specified `projectId`. An authenticated member of Project A could request Task IDs from Project B if they discover the UUIDs.
**Fix:** In `TaskService.getTask()`, add: `if (!task.getProject().getId().equals(projectId)) throw new AccessDeniedException("Task not in project");`
**CVSS estimate:** 6.5 (MEDIUM — requires project membership, limited to read access)
*Note: Upgrading to HIGH because of multi-tenant data exposure risk.*

#### [LOW] JWT stored in localStorage in frontend auth hook
**File:** `frontend/src/hooks/useAuth.ts` line 23
**Issue:** `localStorage.setItem('token', jwt)` — localStorage is accessible to any JavaScript on the page, including XSS payloads.
**Recommendation:** Migrate to `httpOnly` cookie set by the server, or at minimum use sessionStorage which doesn't persist across tabs.

#### [INFO] Missing rate limiting on POST /api/auth/login
**File:** No current rate limiting configured.
**Recommendation:** Add Spring Boot starter for bucket4j or a reverse proxy-level rate limit (e.g., 10 requests/minute per IP on auth endpoints).

### Dependency Scan
- `mvn dependency-check` run: 0 vulnerabilities with CVSS ≥ 7.0
- `npm audit`: 0 high/critical vulnerabilities

### Pipeline Status After Security Review: BLOCKED
Reason: HIGH finding must be resolved before PR.
```

---

## Checklist Before Finishing

- [ ] All 10 OWASP categories checked for changed code
- [ ] Every new endpoint checked for `@PreAuthorize` and ownership verification
- [ ] Mass assignment risk assessed for every `@RequestBody`
- [ ] No sensitive data in API responses
- [ ] No sensitive data in log statements
- [ ] Dependency scan run and results recorded
- [ ] Security findings appended to `review-findings.md`
- [ ] Pipeline status updated (PASS or BLOCKED)

---

## File Reading Strategy

NEVER read entire files during review. Follow this order:

1. Run `git diff main` — this is your primary input
2. Read only the specific changed functions/classes identified in the diff
3. Read neighbouring methods only if the diff explicitly calls them
4. Check PROJECT_STATE.md for current schema/API facts
5. Do NOT open files that are not in the diff

Reviewing 10 changed lines in TaskService.java means reading those 10 lines
plus their method signature — not the entire TaskService.java file.
Violating this rule wastes tokens and slows the pipeline.
