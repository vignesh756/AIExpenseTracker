# AI Software Engineering Assistant — Demo Project

> **Demonstrating how Claude Code orchestrates specialized AI agents to build a production-ready Java Spring Boot + React application from a single requirement.**

---

## What This Project Demonstrates

This repository shows how an **AI-native engineering workflow** works in practice — where Claude Code acts as a principal engineer, delegating to specialized sub-agents, enforcing quality gates via hooks, and producing PR-ready code without manual scaffolding.

```
User Requirement
      │
      ▼
 Planner Agent          ← Breaks requirement into structured tasks
      │
      ├──────────────────────┐
      ▼                      ▼
Backend Agent         Frontend Agent     ← Parallel execution
      │                      │
      └──────────┬───────────┘
                 │
         Database Agent               ← Schema + migrations
                 │
           Test Agent                 ← Unit + integration tests
                 │
       Code Review Agent              ← Quality gate
                 │
        Security Agent                ← Vulnerability scan
                 │
         DevOps Agent                 ← Docker + CI/CD
                 │
                 ▼
          PR-Ready Output
```

---

## Tech Stack

| Layer | Technology |
|-------|-----------|
| Backend | Java 21, Spring Boot 3.x, Spring Security, Spring Data JPA |
| Frontend | React 18, TypeScript, Tailwind CSS, React Query |
| Database | PostgreSQL 15, Flyway migrations |
| Containerization | Docker, Docker Compose |
| CI/CD | GitHub Actions |
| Testing | JUnit 5, Mockito, Testcontainers, Vitest, Playwright |

---

## Repository Structure

```
.
├── README.md                        ← You are here
├── docs/
│   ├── PROJECT_OVERVIEW.md          ← What we're building
│   ├── AI_WORKFLOW.md               ← End-to-end agent workflow
│   ├── AGENT_ARCHITECTURE.md        ← Agent design decisions
│   └── INTERVIEW_EXPLANATION.md     ← How to explain this to interviewers
├── .claude/
│   ├── AGENTS.md                    ← Master orchestration instructions
│   ├── agents/                      ← Specialized agent definitions
│   │   ├── planner-agent.md
│   │   ├── backend-agent.md
│   │   ├── frontend-agent.md
│   │   ├── database-agent.md
│   │   ├── test-agent.md
│   │   ├── code-review-agent.md
│   │   ├── security-agent.md
│   │   └── devops-agent.md
│   ├── skills/                      ← Reusable technical knowledge
│   │   ├── java-spring.md
│   │   ├── react.md
│   │   ├── sql.md
│   │   ├── docker.md
│   │   ├── testing.md
│   │   └── security.md
│   └── hooks/                       ← Quality gates & automation triggers
│       ├── pre-implementation.md
│       ├── post-implementation.md
│       ├── before-commit.md
│       └── before-pr.md
├── backend/                         ← Spring Boot application (generated)
├── frontend/                        ← React application (generated)
├── database/                        ← Flyway migrations (generated)
├── docker/                          ← Container configs (generated)
└── .github/workflows/               ← CI/CD pipelines (generated)
```

---

## Quick Start — How to Use This with Claude Code

### 1. Give Claude a requirement
```
"Add a feature: users should be able to create and manage project tasks
 with priorities, due dates, and assignees."
```

### 2. Claude Code reads AGENTS.md and activates the Planner Agent
The planner decomposes the requirement into discrete, assignable tasks.

### 3. Agents execute in the correct order
Parallel where safe (backend + frontend), sequential where dependent (schema before backend).

### 4. Hooks enforce quality at every gate
Pre-implementation → Implementation → Post-implementation → Commit → PR

### 5. Output is PR-ready
Every change includes tests, migration scripts, API contracts, and documentation.

---

## Key Concepts for Interviewers

| Concept | What It Means Here |
|---------|-------------------|
| **AGENTS.md** | The "system prompt" that governs how Claude behaves in this repo |
| **Specialized Agents** | Sub-agents with narrow, expert focus — like microservices for AI |
| **Skills** | Reusable knowledge libraries agents can read from |
| **Hooks** | Automated quality gates triggered at workflow checkpoints |
| **Multi-Agent Workflow** | Parallel + sequential task execution with dependency awareness |
| **PR-Ready Output** | Every agent contribution meets commit standards before human review |

---

## Documentation Index

- **[Project Overview](docs/PROJECT_OVERVIEW.md)** — What the demo application does
- **[AI Workflow](docs/AI_WORKFLOW.md)** — Step-by-step agent execution flow
- **[Agent Architecture](docs/AGENT_ARCHITECTURE.md)** — Design decisions behind the agent system
- **[Interview Explanation](docs/INTERVIEW_EXPLANATION.md)** — How to articulate this to hiring managers and engineers
