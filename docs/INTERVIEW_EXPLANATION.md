# Interview Explanation Guide

How to explain this project clearly to different audiences — from technical engineers to engineering managers to CTOs.

---

## The One-Sentence Pitch

> "I built a multi-agent AI workflow using Claude Code that takes a plain English requirement and produces a PR-ready Spring Boot + React feature — including database migrations, backend, frontend, tests, and security review — by orchestrating specialized AI agents in parallel."

---

## Explaining to a Senior Engineer

**What they care about:** Is this actually engineering discipline applied to AI, or just a fancy prompt?

**Your explanation:**

"The core insight is that a single AI context window isn't good at doing everything well at once. A Java expert and a security expert and a frontend engineer are different mindsets — they have different knowledge, different heuristics, different things they look for.

So I modeled that: eight specialized agents, each defined in a markdown file with explicit role, inputs, outputs, quality standards, and the files they're allowed to touch. The planner agent builds a dependency graph from the requirement. Agents that have no dependency on each other run in parallel — backend and frontend start simultaneously once the schema is set.

Each agent reads from skill files — reusable knowledge libraries like `java-spring.md` that encode conventions like 'constructor injection only' or 'no business logic in controllers.' This is the equivalent of a team's RFC or engineering standards doc, but actually enforced.

Hooks fire at four checkpoints — pre-implementation, post-implementation, before-commit, and before-PR. These run automated checks like coverage gates, linting, and security scans. The pipeline can't advance until each gate passes.

The output is genuinely PR-ready: migration file, service + controller + entity + DTO on the backend, typed API client + components + pages on the frontend, unit tests + integration tests with Testcontainers + E2E tests with Playwright, code review notes, and an auto-generated PR description."

**Follow-up they'll ask:** *How is this different from just running Claude on the whole codebase?*

"Specialization. A general-purpose prompt tries to be good at everything and is mediocre at everything. When my security agent runs, its entire context is focused on OWASP categories and this specific diff. It's not simultaneously trying to be a good Java developer. The quality bar is higher because the cognitive load per agent is narrower."

---

## Explaining to an Engineering Manager

**What they care about:** Does this reduce time, reduce defects, and fit into the team's existing workflow?

**Your explanation:**

"Think of this as a principal engineer that never gets bored, never skips writing tests because it's Friday, and never forgets to check the security implications of a new endpoint.

The workflow mirrors what a good senior engineer already does: understand the requirement, think about the data model first, write the API contract, implement both sides, write tests, do a self-review, check for vulnerabilities, then prepare the PR. We just distribute those responsibilities to specialized agents that run faster than a human and apply the same checklist every single time.

The impact in practice: a feature that would take a junior developer two days and a senior developer half a day for review takes about thirty minutes end-to-end. The output meets the team's engineering standards because those standards are written into the agent skill files — exactly the way you'd write a team RFC.

Where humans stay in the loop: architectural decisions, requirement ambiguity, security critical findings, and final PR approval. The agents handle the mechanical translation of requirements into code."

---

## Explaining to a CTO / Technical Leader

**What they care about:** Scalability of the pattern, risk, and competitive differentiation.

**Your explanation:**

"This is an implementation of the emerging pattern of 'agent-native engineering.' Instead of AI as a code completion tool, it's AI as a parallel workforce with specialization, coordination, and quality enforcement.

The architectural decisions I made that matter at scale:

**File-based communication over in-context handoffs.** Agents communicate through files in a workspace directory, not through conversational context. This means any agent can be re-run in isolation. It's auditable, reproducible, and debuggable — which is what you need when you're running this in CI.

**Skills as living documentation.** The `java-spring.md` skill file is effectively a machine-readable version of your team's engineering standards. When standards change, you update the skill file, and every future agent invocation reflects the change. No more 'the convention is in the wiki that nobody reads.'

**Hooks as immovable gates.** Agents can't skip the coverage check or the security scan. The hooks are in the workflow definition, not in the agent's discretion. This is the equivalent of required CI checks — even the AI can't bypass them.

**The risk question:** This doesn't replace human review — it makes human review faster and higher signal. The code review agent surfaces MUST-FIX issues so the human reviewer is looking at SUGGESTION-level discussion, not catching missing `@PreAuthorize` annotations. Humans stay in the loop for architecture and final approval.

The competitive angle: teams using this workflow can safely give more complex requirements to junior engineers, because the agent system enforces senior-level discipline on the output before it reaches review."

---

## Explaining the Technical Choices

### "Why AGENTS.md specifically?"

Claude Code has a convention where it reads `.claude/AGENTS.md` at the start of every session. It's the equivalent of a system prompt for the repository — it tells Claude what role to play, what agents exist, when to use them, and what standards to enforce. Without it, Claude is a blank slate. With it, Claude knows it's a principal engineer running a specific workflow on a specific tech stack.

### "Why markdown files for agents instead of code?"

Two reasons: First, markdown is what language models read best — it's their native format. Second, it keeps the agent definitions human-readable. A new engineer can read `backend-agent.md` and understand what the backend agent does, what it won't do, and why. That's documentation and configuration in one file.

### "Why Flyway over Liquibase?"

Flyway's versioned migration model (V1, V2, V3...) is deterministic and easy to reason about. The agent can reliably calculate the next version number. Liquibase's XML format is harder for an agent to generate correctly, and the changeset dependency model adds complexity the agent would need to manage. In a team that already uses Liquibase, the database-agent skill file would be updated accordingly — the agent architecture doesn't care either way.

### "Why Testcontainers for integration tests?"

Because mocking the database in integration tests defeats the purpose. Testcontainers spins up a real PostgreSQL instance in Docker for the test run. This means the integration tests are testing actual SQL, actual Flyway migrations, and actual JPA behavior — not a mock that approximates it. The agent generates tests that catch real bugs.

### "What's the hardest part of this to get right?"

The planner agent. Decomposing a requirement into the right granularity of tasks, identifying the right dependency edges, and finding the right parallelism opportunities is genuinely hard. Too coarse-grained and you lose parallelism. Too fine-grained and the coordination overhead dominates. The planner agent's prompt is the most carefully designed part of the system.

---

## Common Objections and Responses

**"AI just generates code that looks right but has subtle bugs."**

That's why the test agent exists and why the coverage gate is mandatory. AI-generated code that passes a test suite written by a different AI agent with different context is substantially more reliable than AI-generated code alone. The adversarial dynamic between the implementation agents and the test agent is intentional.

**"Your engineers will stop learning if AI writes the code."**

The agents write boilerplate well. Engineers still design the system, write the requirements, make the architectural calls, review the agent output, and learn from what the code review agent flags. The rote work shrinks; the judgment work stays human.

**"What happens when the AI gets it wrong?"**

The same thing that happens when a junior engineer gets it wrong: the code review agent catches it, or the test agent catches it, or the security agent catches it, or the human reviewer catches it. The multi-agent system is defense in depth. No single agent's mistake makes it to production unchecked.

**"This is complex to maintain."**

Less complex than maintaining a large codebase without it. The agent definitions are markdown files. Updating a convention means editing one skill file. The alternative — explaining conventions in PRs and hoping they propagate — scales worse.

---

## Demo Script (5-minute version)

1. **Show the structure** (30 sec): "Here's the repo. The application code doesn't exist yet — only the agent system. Let me give it a requirement."

2. **Give a requirement** (30 sec): Type a clear requirement with acceptance criteria.

3. **Watch the planner** (1 min): Show the task manifest being generated. Point out the dependency graph and which tasks are parallel.

4. **Watch parallel execution** (1 min): Show backend and frontend agents running simultaneously after the migration is written.

5. **Show the test output** (30 sec): Coverage report, test results.

6. **Show the review output** (30 sec): `REVIEW.md` with labeled findings.

7. **Show the PR package** (1 min): The auto-generated PR description, migration file, and complete diff.

8. **Land the point** (30 sec): "Thirty minutes from requirement to PR-ready feature, with the same quality bar I'd apply as a principal engineer. The agent system is the infrastructure; this demo is the proof."
