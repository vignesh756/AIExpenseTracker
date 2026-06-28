# Skills Index — lazy load, never eager load

## Rule
NEVER load all skill files at once.
Load ONLY the skill relevant to the code you are currently writing.
Loading an unused skill wastes ~500 tokens with zero benefit.

## Index

| Skill file      | Load when you are...                                      |
|-----------------|-----------------------------------------------------------|
| java-spring.md  | Writing or reviewing any Java / Spring Boot code          |
| react.md        | Writing or reviewing any TypeScript / React / TSX code    |
| sql.md          | Writing Flyway migrations or raw SQL queries              |
| docker.md       | Touching Dockerfile, docker-compose.yml, or .env files    |
| testing.md      | Test Agent is active or writing any test file             |
| security.md     | Security Agent is active or adding any auth/authz code    |

## Examples
- Backend Agent writing TaskService.java → load java-spring.md only
- Database Agent writing V3 migration → load sql.md only
- Frontend Agent writing PriorityBadge.tsx → load react.md only
- Test Agent writing TaskControllerIT.java → load testing.md + java-spring.md
- Security Agent scanning endpoints → load security.md only
