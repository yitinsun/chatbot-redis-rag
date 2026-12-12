# Agent governance (chatbot-redis-rag)

This repo is a gated SDLC. Specs in `specs/greenfield/` are binding for the backend. Do not invent routes, model ids, dependencies, or coverage numbers.

File map: `.assets/SDD-Structure.txt`. The design note `.assets/chatbot-redis-rag.md` is an input. Where it disagrees, `specs/scenarios/03-ambiguous.md` is the v1 pick. Do not implement the discarded option.

Cursor skill loader: `.cursor/skills/chatbot-sdlc/SKILL.md` (opt-in). Scenario files under `specs/scenarios/` are evaluation indexes. They do not generate code.

## Before any work

1. Read `.assets/SDD-Structure.txt`, `specs/greenfield/INSTRUCTIONS.md`, and `specs/greenfield/ORCHESTRATION_MANIFEST.md`.
2. Use the other specs only for their role:
   - Product: `specs/greenfield/PRD.md`
   - Design: `specs/greenfield/SYSTEM_DESIGN.md`
   - Stack: `specs/greenfield/TECH_STACK.md`
   - Tests: `specs/greenfield/TESTING_PLAN.md`
   - Language: `specs/domain/glossary.md`
   - Wire contract: `specs/contracts/http.md` (same paths and JSON fields as `PRD.md`)
   - Decisions already made: `specs/scenarios/03-ambiguous.md`
   - React client: `specs/frontend/PRD.md`, `DESIGN.md`, `TECH_STACK.md`, `TESTING_PLAN.md`
3. `specs/brownfield/recap.md` is the only playbook. It writes the two `.assets` brochures and does not change Java or the HTTP contract. A further playbook applies only after a new human signature. One playbook per change.

## Gate 2 lock (Stage 3)

Do not create or edit `backend/pom.xml`, `backend/src/**`, or other functional Java until the workspace root contains `GATE2_APPROVAL.txt` with a line `[APPROVED: HUMAN_ENGINEER_ID]`.

Allowed before approval: `specs/**`, `AGENTS.md`, `.cursor/rules/**`, `.cursor/skills/**`, `.assets/**`, `Dockerfile`, `docker-compose.yml`, `SDLC_AUDIT_LOG.json`, `SDLC_METRICS.json`.

If the approval file is missing, refuse to implement and tell the operator to write it (and optionally `git tag gate2-approved`).

## After approval

- Stage 3, in order, all three before tests:
  - **3A** Boot app, `application.yml`, Redis vector auto-config, `CorsConfig`
  - **3B** `IngestionService` and `docs/knowledge-base.txt`
  - **3C** `RagConfig` and `ChatController` (`/api/chat`, `/api/documents/ingest`)
- Stage 4–5: `TESTING_PLAN.md`. From `backend/`, `mvn clean test`, JaCoCo line coverage ≥ 80%, no `@Disabled` / `@Ignore`. Tests use doubles. They must not call OpenAI or Redis Cloud. Max **3** repair retries, then Safe-Stop.
- Stage 6–7: container, then measured entries in `SDLC_METRICS.json` and the Outputs section of `specs/scenarios/01-greenfield.md`.
- Log every mutation in `SDLC_AUDIT_LOG.json` (`INSTRUCTIONS.md`). Never write an API key, a Redis password, or a `redis://` URI that contains a password into that log, `SDLC_METRICS.json`, or scenario Outputs. Name `OPENAI_API_KEY` and `REDIS_PASSWORD`; do not copy their values.

## High impact — stop and ask

Path or JSON-field changes in `specs/contracts/http.md`, `backend/pom.xml` dependencies not listed in `TECH_STACK.md`, replacing Redis Cloud with Docker or an in-memory store, adding a `@Tool` method, adding chat-memory, or lowering the 80% / mandatory test bar.

## Out of the backend v1

WebSocket, STOMP, SSE, token streaming, a second provider, native audio, chat-memory (in-memory window, JDBC, or Redis chat memory), any `@Tool`, Dockerized Redis, Memurai, TLS to Redis, Spring Security, actuator, springdoc. Retrieval context is Redis vector search only.

## Frontend

Specs in `specs/frontend/` and `.cursor/rules/20-frontend-react.mdc` are binding when building the React client. Node.js 24 is not a backend dependency. Do not generate `frontend/src/**` or `frontend/package.json` during the Java stages. The client speaks only the JSON in `specs/contracts/http.md`. It does not add routes.
