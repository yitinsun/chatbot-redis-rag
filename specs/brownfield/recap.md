# Recap: write the SDD summary and the page guidelines

Documentation playbook for `chatbot-redis-rag`. It does not generate Java, routes, dependencies, or tests. Gate 4 is already green. One change: two brochures under `.assets/`.

The shape comes from the sibling lab files:

* `C:\dev\ws\github\agenticAI\chatbot-react-spring-AI\1\chatbot-react-spring-AI\.assets\SDD-Summary-Report.md`
* `C:\dev\ws\github\agenticAI\chatbot-react-spring-AI\1\chatbot-react-spring-AI\.assets\Chatbot-Guidelines.md`

Copy the section order. Do not copy that lab. It is a WebSocket voice service with MySQL session memory and two fact tools. This repo is HTTP JSON, Redis vectors, and one complete reply.

## 1. Files to write

| Output | Role |
| --- | --- |
| `.assets/SDD-Summary-Report.md` | How spec-driven development ran on this repo. One heading per markdown file. It does not generate code. |
| `.assets/Chatbot-Guidelines.md` | Brochure for the person on the page: purpose, principles, one turn, and the manual. It does not add paths or model ids. |

Also update the index so the tree stays true:

* `.assets/SDD-Structure.txt` lists `recap.md` and the two brochures.
* `specs/scenarios/02-brownfield.md` names this playbook. Outputs name the two brochures only. Do not invent a test count.
* `AGENTS.md` names this file as the only brownfield playbook. A later playbook still needs a new human signature.
* Append `SDLC_AUDIT_LOG.json`. Do not rewrite earlier entries. Do not write `OPENAI_API_KEY`, `REDIS_PASSWORD`, or a `redis://` URI that contains a password.

## 2. Read before writing

1. `.assets/SDD-Structure.txt` and `AGENTS.md`.
2. `specs/greenfield/PRD.md`, `SYSTEM_DESIGN.md`, `TECH_STACK.md`, `TESTING_PLAN.md`, `INSTRUCTIONS.md`, `ORCHESTRATION_MANIFEST.md`.
3. `specs/contracts/http.md` and `specs/domain/glossary.md`.
4. `specs/scenarios/01-greenfield.md`, `02-brownfield.md`, `03-ambiguous.md`.
5. `specs/frontend/PRD.md`, `DESIGN.md`, `TECH_STACK.md`, `TESTING_PLAN.md`.
6. `README.md`, `.cursor/rules/*.mdc`, `.cursor/skills/chatbot-sdlc/SKILL.md`.
7. `frontend/package.json` for pins the spec does not freeze. `backend/target/site/jacoco/jacoco.csv` only if a new `mvn clean test` was run. Otherwise copy the ratio already recorded in scenario 01.

The design note `.assets/chatbot-redis-rag.md` is an input. Where it disagrees, `specs/scenarios/03-ambiguous.md` wins. The note names `REDIS_PASSWORD` and does not contain the value or a credentialed `redis://` URI. Brochures must not add either.

## 3. Facts the brochures must use

**Backend.** Java 21, Spring Boot parent 4.1.1, Spring AI BOM 2.0.1, Maven 3.9+, servlet MVC (`spring-boot-starter-webmvc`). Group `com.agenticai`, artifact `chatbot-backend` 1.0.0, package `com.agenticai.chatbot`, application name `chatbot-redis-rag`, port 8080. Allow-list: `spring-ai-starter-model-openai`, `spring-ai-starter-vector-store-redis`, `spring-ai-vector-store-advisor`, `spring-boot-starter-test`, JaCoCo 0.8.12, line ratio at least 0.80. No WebFlux, STOMP, SSE, token streaming, chat-memory, `@Tool`, Spring Security, actuator, springdoc, Dockerized Redis, Memurai, or TLS.

**Models.** Chat `gpt-4o-mini` temperature 0.3. Embeddings `text-embedding-3-small`. `OPENAI_API_KEY` has no default.

**Redis.** Cloud host `stelliform-impartial-belief-26397.db.redis.io`, port `11238`, username `default`. Password is `${REDIS_PASSWORD}` with no default. `spring.data.redis.client-type: jedis`. TLS off. Index `chatbot-rag-idx`, prefix `doc:`, `initialize-schema: true`. Retrieval top 4 at similarity 0.55. Chunk size 400, minimum 100 characters, separators kept. Compose does not start Redis.

**Contract.** `POST /api/chat` body `{message}` → 200 `{reply, timestamp}` or 400 empty if blank. `POST /api/documents/ingest` body `{title, content}` → 200 `{status: indexed, source, chunks}` or 400 `{"error":"Content is required"}`. Blank title becomes `user-note-<epochMillis>`. CORS origin `http://localhost:5173` on `/api/**`. No Vite proxy. `API_BASE` is `http://localhost:8080/api`.

**Gate 4 measurement already on file.** `mvn clean test` in `backend/` at 2026-12-11T18:08:44Z. Tests 12, failures 0, errors 0. JaCoCo line ratio 0.9545454545454546 (63 covered, 3 missed). Do not replace this with an estimate. Image and container claims must match `specs/scenarios/01-greenfield.md`. Do not say the container was started unless that run happened.

**Frontend.** Node.js 24 is not a backend dependency. React 19, Tailwind CSS 4, `lucide-react`, Vite from the React TypeScript template, no proxy, no coverage percentage. Manual checks only. The spec says TypeScript 5. `frontend/package.json` currently has the template's TypeScript 7 pin. Say both. Do not "fix" the pin in this playbook.

**Page strings.** Copy them from `specs/frontend/PRD.md` and `DESIGN.md`. Do not paraphrase the welcome line, the backend-down line, the ingest success line, or the ingest error line.

## 4. Shape of `SDD-Summary-Report.md`

Title: `SDD summary — chatbot-redis-rag`. State the date and that the report does not generate code.

1. **What Spec-Driven Development meant on this project.** Four kinds of document: generator specs (`specs/greenfield/`, `specs/frontend/`), this documentation playbook (`specs/brownfield/recap.md`), evaluation indexes (`specs/scenarios/`), and agent controls (`AGENTS.md`, instructions, manifest, `.cursor/rules`, the skill). What worked: Gate 2 file `[APPROVED: yitin]`, separate product/design/stack/test/contract files, ordered 3A→3B→3C, doubles, the measured test run, Stage 7 still open. Tendency: one behavior per file role, high-impact stops, written picks in `03-ambiguous.md`, drift risk if the design note's password sample is treated as the running YAML.
2. **Every markdown file — key points.** One subsection per file in section 2 of this playbook, plus this recap. Each subsection ends with **Consideration.**
3. **Important considerations.** Ten to twelve numbered rules: separate generators from indexes, Gate 2 before Java, one HTTP contract, named dependencies, written picks, copy measurements, name secrets without values, Jedis not Lettuce, Redis Cloud not a container, no chat-memory and no `@Tool`, re-plan if `PRD.md` or `SYSTEM_DESIGN.md` changes, open `http://localhost:5173` so the origin matches CORS.
4. **Naming conventions.** This repo's `ALL_CAPS` role names and `http.md`. Then the same external habits the sibling report lists (Spec Kit, Kiro, BMAD, arc42, ADRs, Diátaxis, C4, contract-first, agent entrypoints), retargeted at HTTP and Redis. Do not tell the reader to rename `PRD.md` or `http.md`.
5. **Common issues.** Gate 2 missing. Unlisted dependency. A request for WebSocket, tools, chat-memory, Docker Redis, or TLS. Invented coverage. A secret in the audit log. A rewritten audit log. `@Disabled`. `No plugin found for prefix 'spring-boot'` (run from the repo root or from `backend/`). `WRONGPASS` because the shell still has an old `REDIS_PASSWORD` (refresh it from the user environment; a new terminal inside an already-open editor does not reload the registry). `JedisConnectionFactory` missing when `client-type` is unset. OpenAI 429 while the index is created (the account has no credits; the embeddings call learns the vector size). Port 8080 already in use. The page on `127.0.0.1:5173` failing CORS. Backend-down copy on the page. The container described as running.
6. **Short reading order.** Point at `AGENTS.md`, `README.md`, this summary, the guidelines, the PRD, `http.md`, `SYSTEM_DESIGN.md`, both tech stacks, both test plans, `03-ambiguous.md`, `INSTRUCTIONS.md`.

## 5. Shape of `Chatbot-Guidelines.md`

Title: `Redis RAG chatbot — guidelines`. State that paths and model ids stay in the specs. Start commands may be repeated in short form. Do not paste a key or a Redis password.

1. **Business purpose.** One person types questions against a Redis vector index and can paste a note into that index. One Spring MVC service and one React page. No account. No voice. No memory of earlier turns.
2. **Design principles.** Ten principles taken from the PRD and `03-ambiguous.md`: two JSON posts, one complete reply, Redis vectors only, top 4 at 0.55, the system prompt that refuses fabricated facts, seed file that must not stop startup, CORS plus direct `API_BASE`, Jedis and TLS off, one page, tests that do not call OpenAI or Redis Cloud.
3. **How one turn is answered.** A Mermaid flowchart for ask and a second flowchart for where the page, the API, OpenAI, and Redis Cloud sit. Include the model table and the two HTTP error bodies. Say that a live Redis or model failure may be a server error and must not echo the key or the password.
4. **User manual.** Before opening the page: set `OPENAI_API_KEY` and `REDIS_PASSWORD` in that shell, username `default`, start from `backend/` or the repo root, then `npm run dev` in `frontend/`, open `http://localhost:5173`. Screen: header, drawer, transcript, composer, using the strings in the frontend PRD. Stuck states: backend down, blank send disabled, ingest error in rose with an X, OpenAI credits, `WRONGPASS`, port in use.
5. **What this version does not do.** The out-of-v1 list from the PRD. State the image and container exactly as `specs/scenarios/01-greenfield.md` records them. Do not claim the container is running.

## 6. Stop

Do not add a path, a JSON field, a dependency, a `@Tool`, chat-memory, or a coverage number. Do not build the Docker image as part of this playbook. Do not copy the sibling's frame types, MySQL tables, or JaCoCo ratios.
