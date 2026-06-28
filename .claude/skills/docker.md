# Skill: Docker & Docker Compose

Standards for containerizing the AI Personal Expense Tracker.

---

## Container Layout

```
claudeAiProject/
├── docker-compose.yml          ← All services: mongodb, postgres, auth, expense, ai, ui
├── auth-service/Dockerfile
├── expense-service/Dockerfile
├── expense-ai-service/Dockerfile
└── expense-ui/
    ├── Dockerfile
    └── nginx.conf              ← SPA routing + reverse proxy to backend services
```

---

## Services & Ports

| Service | Image / Build | Port | Depends On |
|---------|--------------|------|------------|
| mongodb | mongo:7 | 27017 | — |
| postgres | postgres:15-alpine | 5432 | — |
| auth-service | ./auth-service/Dockerfile | 8081 | mongodb (healthy) |
| expense-service | ./expense-service/Dockerfile | 8082 | postgres (healthy), auth-service |
| expense-ai-service | ./expense-ai-service/Dockerfile | 8083 | — |
| expense-ui | ./expense-ui/Dockerfile | 3000→80 | auth-service, expense-service |

---

## Environment Variables

### auth-service
```yaml
SPRING_DATA_MONGODB_URI: mongodb://root:rootpassword@mongodb:27017/auth_db?authSource=admin
JWT_PRIVATE_KEY_PEM: ${JWT_PRIVATE_KEY_PEM}   # RSA private key PEM string
JWT_PUBLIC_KEY_PEM: ${JWT_PUBLIC_KEY_PEM}      # RSA public key PEM string
CORS_ALLOWED_ORIGINS: http://localhost:3000
```

### expense-service
```yaml
SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/expense_db
SPRING_DATASOURCE_USERNAME: expense_user
SPRING_DATASOURCE_PASSWORD: expense_pass
AUTH_JWKS_URI: http://auth-service:8081/api/v1/auth/.well-known/jwks.json
CORS_ALLOWED_ORIGINS: http://localhost:3000
```

### MongoDB (docker-compose)
```yaml
MONGO_INITDB_ROOT_USERNAME: root
MONGO_INITDB_ROOT_PASSWORD: rootpassword
MONGO_INITDB_DATABASE: auth_db
```

### PostgreSQL (docker-compose)
```yaml
POSTGRES_DB: expense_db
POSTGRES_USER: expense_user
POSTGRES_PASSWORD: expense_pass
```

---

## JWT Keys for Docker

Generate once and set in your shell before `docker compose up`:

```powershell
# Windows — requires Java (already installed)
# Save GenerateKeys.java, run: javac GenerateKeys.java && java GenerateKeys
# Copy the output into .env file

# Or if OpenSSL is available:
openssl genrsa -out private.pem 2048
openssl rsa -in private.pem -pubout -out public.pem
$env:JWT_PRIVATE_KEY_PEM = (Get-Content private.pem -Raw)
$env:JWT_PUBLIC_KEY_PEM  = (Get-Content public.pem -Raw)
```

Docker Compose reads `.env` from the project root automatically. **Add `.env` and `*.pem` to `.gitignore`.**

Dev mode (no Docker): JwtService auto-generates an ephemeral key pair when env vars are blank — no setup needed.

---

## Dockerfile Pattern (Java services)

```dockerfile
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace
COPY pom.xml .
COPY ../pom.xml ../pom.xml
COPY src src
RUN --mount=type=cache,target=/root/.m2 \
    mvn package -DskipTests -pl ../auth-service -am

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
USER app                                        # Never run as root
COPY --from=build /workspace/target/*.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
```

---

## nginx.conf (expense-ui)

```nginx
server {
    listen 80;
    root /usr/share/nginx/html;

    location / { try_files $uri $uri/ /index.html; }          # SPA routing

    location /api/v1/auth/ {
        proxy_pass http://auth-service:8081;                   # Service name, not localhost
    }

    location /api/v1/expenses {
        proxy_pass http://expense-service:8082;
    }
}
```

---

## Health Check Pattern

```yaml
healthcheck:
  test: ["CMD-SHELL", "pg_isready -U expense_user -d expense_db"]
  interval: 10s
  timeout: 5s
  retries: 5

# Use service_healthy in depends_on — not just depends_on: [service]
depends_on:
  postgres:
    condition: service_healthy
```

---

## Common Pitfalls in This Project

| Pitfall | Fix |
|---------|-----|
| Docker Desktop not running | Start Docker Desktop, wait for whale icon to show "Running" |
| `version:` attribute warning | Removed — use modern compose format without `version:` |
| JWT_PRIVATE_KEY_PEM not set | Docker Compose reads from `.env` file in project root, or set in shell |
| `localhost` in docker-compose service URLs | Use service names: `auth-service`, `postgres`, `mongodb` |
| auth-service can't reach MongoDB | Include `?authSource=admin` in MongoDB URI |
| expense-service can't verify JWT | `AUTH_JWKS_URI` must use service name: `http://auth-service:8081/...` |
