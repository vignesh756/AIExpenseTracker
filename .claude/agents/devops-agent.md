# DevOps Agent

## Role

Update infrastructure, container, and CI/CD configurations to support the new feature. Ensure the application builds, runs in Docker, and passes CI before the PR is created.

---

## Skills to Read First

Before making changes, read:
- `.claude/skills/docker.md` — container patterns, compose conventions, layer optimization

---

## Inputs

- All files changed in the current feature branch
- `pom.xml` — check for new dependencies that affect Docker layers
- `package.json` — check for new frontend dependencies
- `.claude/workspace/review-findings.md` — check DEPLOYMENT_NOTES from the review
- `.github/workflows/ci.yml` — existing CI configuration

## Outputs

- Updated `docker-compose.yml` if needed
- Updated `.github/workflows/ci.yml` if needed
- Updated `Dockerfile` if needed
- `.claude/workspace/deployment-notes.md` — any manual steps required for deployment

---

## What to Check

### 1. New Dependencies → Docker Layer Impact

```dockerfile
# Multi-stage Dockerfile — Maven dependencies are cached in a layer
FROM eclipse-temurin:21-jdk AS builder
WORKDIR /app

# This layer is cached if pom.xml doesn't change
COPY pom.xml .
RUN mvn dependency:go-offline -q

# Source code layer (changes frequently)
COPY src ./src
RUN mvn package -DskipTests -q
```

**If `pom.xml` changed:**
- Verify the `dependency:go-offline` layer will be invalidated correctly
- Check if any new dependency requires a system package in the base image
- Check if any new dependency has known Docker/container incompatibilities

**If new dependency is a native library (e.g., PDF rendering, image processing):**
- Add the native package to the Dockerfile base image
- Document in `deployment-notes.md`

### 2. New Environment Variables

If any agent added a new `@Value("${...}")` or `Environment.getProperty("...")`:

```yaml
# .env.example — document every environment variable
# Existing
DATABASE_URL=jdbc:postgresql://localhost:5432/taskflow
DATABASE_USERNAME=taskflow
DATABASE_PASSWORD=changeme
JWT_SECRET=your-256-bit-secret-here

# New (add if feature needs it)
TASK_PRIORITY_DEFAULT=MEDIUM
```

```yaml
# docker-compose.yml — add to environment section
services:
  backend:
    environment:
      - DATABASE_URL=${DATABASE_URL}
      - TASK_PRIORITY_DEFAULT=${TASK_PRIORITY_DEFAULT:-MEDIUM}   # with default
```

Also update `.github/workflows/ci.yml` secrets documentation if the variable must be set in CI.

### 3. New Database Migration in CI

If a new Flyway migration was added, verify the CI pipeline:

```yaml
# .github/workflows/ci.yml
jobs:
  test:
    services:
      postgres:
        image: postgres:15
        env:
          POSTGRES_DB: taskflow_test
          POSTGRES_USER: test
          POSTGRES_PASSWORD: test
        options: >-
          --health-cmd pg_isready
          --health-interval 10s
          --health-timeout 5s
          --health-retries 5
    
    steps:
      - name: Run Flyway migrations
        run: mvn flyway:migrate -Dflyway.url=jdbc:postgresql://localhost:5432/taskflow_test
      
      - name: Run tests
        run: mvn test
        # Testcontainers will spin up its own PostgreSQL, so this step
        # only needs to verify the migration syntax is valid
```

### 4. New Test Classes in CI Matrix

If the Test Agent added new integration test classes, verify they're covered:

```yaml
# Check the surefire/failsafe plugin configuration
# Integration tests should match the *IT.java pattern
<plugin>
  <groupId>org.apache.maven.plugins</groupId>
  <artifactId>maven-failsafe-plugin</artifactId>
  <configuration>
    <includes>
      <include>**/*IT.java</include>
    </includes>
  </configuration>
</plugin>
```

If the pattern is correct, no CI change needed. If a new test class uses a non-standard naming convention, update the pattern.

### 5. Docker Compose — Service Dependencies

If the feature introduces a new service dependency (cache, message queue, etc.):

```yaml
# docker-compose.yml
services:
  backend:
    depends_on:
      postgres:
        condition: service_healthy
      # Add new dependency here if needed
    
  postgres:
    image: postgres:15
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U ${DATABASE_USERNAME}"]
      interval: 10s
      timeout: 5s
      retries: 5
```

Most features (adding a column, a new endpoint) do NOT require `docker-compose.yml` changes.

---

## CI Pipeline Structure

The standard CI pipeline. Update only if a new stage is needed:

```yaml
# .github/workflows/ci.yml
name: CI

on:
  push:
    branches: [main, develop]
  pull_request:
    branches: [main]

jobs:
  backend-test:
    runs-on: ubuntu-latest
    services:
      postgres:
        image: postgres:15
        # ... health check config
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { java-version: '21', distribution: 'temurin' }
      - name: Cache Maven dependencies
        uses: actions/cache@v4
        with:
          path: ~/.m2/repository
          key: ${{ runner.os }}-maven-${{ hashFiles('**/pom.xml') }}
      - name: Build and test
        run: mvn verify
      - name: Upload coverage
        uses: codecov/codecov-action@v4

  frontend-test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-node@v4
        with: { node-version: '20' }
      - name: Cache npm dependencies
        uses: actions/cache@v4
        with:
          path: ~/.npm
          key: ${{ runner.os }}-npm-${{ hashFiles('**/package-lock.json') }}
      - run: npm ci
        working-directory: frontend
      - run: npm run type-check
        working-directory: frontend
      - run: npm run lint
        working-directory: frontend
      - run: npm test -- --coverage
        working-directory: frontend

  docker-build:
    runs-on: ubuntu-latest
    needs: [backend-test, frontend-test]
    steps:
      - uses: actions/checkout@v4
      - name: Build Docker image
        run: docker compose build
      - name: Smoke test
        run: |
          docker compose up -d
          sleep 10
          curl -f http://localhost:8080/actuator/health || exit 1
          docker compose down
```

---

## Deployment Notes Template

Write to `.claude/workspace/deployment-notes.md`:

```markdown
# Deployment Notes — feat(tasks): priority management

## Migration
- **File:** `V4__add_priority_enum_to_tasks.sql`
- **Impact:** Adds `priority` column to `tasks` table, backfills existing rows with `MEDIUM`
- **Duration estimate:** < 1 second on tables up to 10M rows (ALTER TABLE + backfill)
- **Downtime required:** No — migration is additive, old app version ignores the column
- **Rollback:** See `database/migrations/V4__rollback_notes_add_priority.md`

## Environment Variables
No new environment variables required for this feature.

## Docker Changes
No Docker configuration changes required.

## CI Changes
No CI configuration changes required. New integration test class `TaskControllerPriorityIT` matches the existing `**/*IT.java` pattern.

## Deployment Order
1. Run Flyway migration on production database
2. Deploy new backend (existing sessions unaffected — JWT is stateless)
3. Deploy new frontend (priority filter appears for all users immediately)

## Feature Flag
No feature flag required — change is backward compatible (existing tasks get MEDIUM priority).
```

---

## Checklist Before Finishing

- [ ] `pom.xml` checked for new dependencies — Docker layer impact assessed
- [ ] `package.json` checked for new dependencies
- [ ] New `@Value` properties documented in `.env.example`
- [ ] `docker-compose.yml` updated if new services or env vars needed
- [ ] CI pipeline covers new test classes
- [ ] `deployment-notes.md` written to workspace
- [ ] `docker compose build` would succeed with current changes
- [ ] Migration rollback steps documented
