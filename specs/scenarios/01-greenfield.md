# Greenfield scenario

**Intent:** build the chatbot backend from specs. This file is an evaluation index. It does not generate code. The file map is `.assets/SDD-Structure.txt`.

## Decomposition

1. Requirements → `specs/greenfield/PRD.md` and `specs/contracts/http.md` (Gate 1: `/api/chat`, `/api/documents/ingest`, Java 21, servlet MVC, Redis Cloud).
2. Architecture → `SYSTEM_DESIGN.md`, `TECH_STACK.md` (Gate 2: a human line `[APPROVED: …]` in `GATE2_APPROVAL.txt`).
3. Implementation in order, after approval (Gate 3 sync):
   - **3A** Boot app, Redis vector settings, `CorsConfig`
   - **3B** `IngestionService` and `docs/knowledge-base.txt`
   - **3C** `RagConfig` and `ChatController`
4. Tests / compliance (Gate 4): `mvn clean test` from `backend/`, JaCoCo ≥ 80%, doubles only, no `@Disabled`.

**Orchestration path:** Stages 1→2→HITL→3A→3B→3C→4, as in `specs/greenfield/ORCHESTRATION_MANIFEST.md`.

**Validation (when Stage 4 runs):** `IngestionServiceTest`, `ChatControllerTest`. Command: `mvn clean test` on JDK 21 from `backend/`.

**Outputs present in the workspace:**

- Backend sources: `backend/pom.xml`, `backend/src/main/java/com/agenticai/chatbot/` (`ChatbotApplication`, `config/RagConfig`, `config/CorsConfig`, `controller/ChatController`, `service/IngestionService`), `backend/src/main/resources/application.yml` (`spring.data.redis.client-type: jedis`), `backend/src/main/resources/docs/knowledge-base.txt`, and tests `IngestionServiceTest`, `ChatControllerTest`.
- Root `pom.xml` is an aggregator (`packaging` `pom`, module `backend`). `mvn spring-boot:run` from the repo root runs the backend module. The design note still shows `cd backend` first. Both start the same module.
- `mvn clean test` in `backend/` finished at 2026-12-11T18:08:44Z. Tests run: 12. Failures: 0. Errors: 0. JaCoCo line ratio 0.9545454545454546 (63 covered, 3 missed) from `backend/target/site/jacoco/jacoco.csv`. The 0.80 check passed.
- `backend/Dockerfile` and root `docker-compose.yml` are present. `docker compose build` finished at 2026-12-12T01:17:35Z and named `chatbot-redis-rag:1.0.0`. The container was not started. Port 8080 was already served by `mvn spring-boot:run`; a chat request returned 200. `OPENAI_API_KEY` and `REDIS_PASSWORD` are not written here.
- `gate2-approved` was not created. `GATE2_APPROVAL.txt` is the required human gate. The manifest allows that tag or a documented snapshot, and `AGENTS.md` marks the tag optional. HEAD is `2bbaa51`, which contains only a two-line README. The specs and the approval file are uncommitted, so that tag would not be a Stage 3 rollback point.
- Operator smoke on 2026-12-11, after `REDIS_PASSWORD` was taken from the user environment: the log contains `Started ChatbotApplication` and `Loaded initial knowledge base into Redis Vector Store`. `POST /api/chat` returned 200. A blank message returned 400.
- `frontend/` exists after a separate approval of `specs/frontend/`. It is outside this backend graph. `npm run build` succeeded. A Vite dev server on port 5173 returned HTTP 200 with title `Spring AI RAG Assistant`.

Policy: `specs/greenfield/ORCHESTRATION_MANIFEST.md`. Stage 7 is recorded. `stage7_epoch_ms` is 1797038255141. `stage1_epoch_ms` was never recorded, so `end_to_end_latency_ms` stays null. The JaCoCo ratio is the Gate 4 measurement above, not a new test run.
