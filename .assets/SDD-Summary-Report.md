# SDD summary — chatbot-redis-rag

Written 2026-12-11 from the specs and the build that followed them. The procedure is `specs/brownfield/recap.md`.

This report does not generate code.

## Contents

1. [What Spec-Driven Development meant on this project](#1-what-spec-driven-development-meant-on-this-project)
2. [Every markdown file — key points](#2-every-markdown-file--key-points)
3. [Important considerations](#3-important-considerations)
4. [Naming conventions](#4-naming-conventions-here-and-how-other-projects-name-the-same-ideas)
5. [Common issues and what to do](#5-common-issues-and-what-to-do)
6. [Short reading order](#6-short-reading-order)

## 1. What Spec-Driven Development meant on this project

Spec-Driven Development (SDD) here means `.assets/SDD-Structure.txt` plus the markdown under `specs/` are the source of behavior. Code is a later reading of those files. An agent does not invent a path, a model id, a Maven dependency, or a coverage number that the specs do not already name.

The experience of this repo split SDD into four kinds of document:

| Kind | Where | Role |
| --- | --- | --- |
| Generator specs | `specs/greenfield/` and `specs/frontend/` | These files are allowed to cause code, at their gates. |
| Documentation playbook | `specs/brownfield/recap.md` | Writes the two brochures in `.assets/`. It does not change Java or the HTTP contract. |
| Evaluation indexes | `specs/scenarios/` | They record what should be true. They do not create tasks or code. |
| Agent controls | `AGENTS.md`, `INSTRUCTIONS.md`, `ORCHESTRATION_MANIFEST.md`, `.cursor/rules/*.mdc`, `.cursor/skills/chatbot-sdlc/SKILL.md` | These tell the agent when to stop. They are not the product. |

The design note `.assets/chatbot-redis-rag.md` supplied the domain. Where it disagreed, `specs/scenarios/03-ambiguous.md` is the v1 pick.

### What worked

- Gate 2 was a file. `backend/pom.xml` and `backend/src/**` stayed locked until `GATE2_APPROVAL.txt` contained `[APPROVED: yitin]`. The optional git tag `gate2-approved` was not created.
- Product, design, stack, tests, the wire contract, and the closed choices were separate files. Paths and JSON fields exist in both `PRD.md` and `specs/contracts/http.md`, and they match.
- The build stayed the ordered pipeline: 3A boot, Redis, and CORS; 3B ingestion and the seed file; 3C `RagConfig` and `ChatController`. Tests use doubles. They do not call OpenAI or Redis Cloud.
- `mvn clean test` in `backend/` on 2026-12-11T18:08:44Z was 12 tests, 0 failures, 0 errors, JaCoCo line ratio 0.9545454545454546 (63 covered, 3 missed). The client plan has no coverage percentage, so none was invented.
- `backend/Dockerfile` and root `docker-compose.yml` exist. `docker compose build` at 2026-12-12T01:17:35Z named `chatbot-redis-rag:1.0.0`. The container was not started. `stage7_epoch_ms` is 1797038255141. `stage1_epoch_ms` was never recorded, so end-to-end latency stays null.
- A later repair set `spring.data.redis.client-type: jedis` and added a root aggregator `pom.xml`. That repair is recorded in the audit log and in scenario 01. It is not a second product.
- The React page was generated only after a separate approval of `specs/frontend/`. It speaks the two JSON posts and does not add routes.

### Tendency

SDD in this form tends toward small, named artifacts and hard stops.

- One behavior, one file role. A design note that mentions WebSocket, chat-memory, a tool, Docker Redis, or a password default stays context until `03-ambiguous.md` picks the other option.
- High-impact moves (a new path or JSON field, a `pom` dependency outside `TECH_STACK.md`, lowering the 80% bar) wait for a human signature.
- Ambiguity is a written pick: Redis Cloud, TLS off, password with no default, Boot 4.1.1 and Spring AI 2.0.1, HTTP not WebSocket, no chat-memory and no `@Tool`, Jedis, CORS plus a direct `API_BASE`.
- The agent is governed by files it must re-read (`AGENTS.md`, rules), not by chat memory.
- The risk that grows with SDD is drift. The design note names `REDIS_PASSWORD` and must not grow a default or a credentialed `redis://` URI. The running YAML must not either. Specs win.

### Technology the specs actually bound

**Backend.** Java 21, Spring Boot parent 4.1.1, Spring AI BOM 2.0.1, Maven 3.9+, artifact `chatbot-backend` 1.0.0, package `com.agenticai.chatbot`. Servlet MVC, not WebFlux. JaCoCo 0.8.12 line coverage at least 0.80. Allow-list: `spring-boot-starter-webmvc`, `spring-ai-starter-model-openai`, `spring-ai-starter-vector-store-redis`, `spring-ai-vector-store-advisor`, and `spring-boot-starter-test`. No Spring Security, springdoc, actuator, STOMP, SSE, JPA, or a Redis chat-memory starter.

**Models.** Chat `gpt-4o-mini` at temperature 0.3. Embeddings `text-embedding-3-small`. `OPENAI_API_KEY` has no default.

**Data.** Redis Cloud only. Host `stelliform-impartial-belief-26397.db.redis.io`, port `11238`, username `default`. Password property `REDIS_PASSWORD` with no default. Client type `jedis`. TLS off. Index `chatbot-rag-idx`, prefix `doc:`, schema initialized on startup. Retrieval is the top 4 chunks at similarity 0.55. Compose does not start Redis.

**Contract.** `specs/contracts/http.md` matches the PRD. `POST /api/chat` and `POST /api/documents/ingest`. A blank ask is 400 with an empty body. A blank ingest is 400 `{"error":"Content is required"}`.

**Frontend.** Node.js 24 is not a backend dependency. React 19, Tailwind CSS 4, `lucide-react`, and the Vite React TypeScript template. Port 5173. `API_BASE` is `http://localhost:8080/api`. No Vite proxy. CORS on the backend allows `http://localhost:5173`. No component kit and no coverage percentage. The spec says TypeScript 5. The installed template pin in `frontend/package.json` is TypeScript 7.

**Evidence files (not markdown).** `GATE2_APPROVAL.txt`, `SDLC_AUDIT_LOG.json`, `SDLC_METRICS.json`, `backend/target/site/jacoco/jacoco.csv`.

## 2. Every markdown file — key points

### Root

#### `README.md`

How to run the lab: prerequisites, an environment-variable table, Windows and Unix setup, the API, the page, Compose, and `mvn clean test`. Placeholders are `your-key-here` and `your-redis-password`. The process does not load a `.env` file. `.gitignore` ignores `.env` so a local secret file is not committed.

**Consideration.** A user-level variable is invisible to a process that is already running, including an editor that then opens a terminal. Reload the variables in that shell. Do not start a second backend while port 8080 is taken. Do not add a dotenv library so that a `.env` file loads itself.

#### `AGENTS.md`

The halt document the agent reads first. Lists which spec has which role. Gate 2 lock. After approval: 3A, 3B, 3C, then `mvn clean test`. High-impact stop. Out of the backend: WebSocket, STOMP, SSE, token streaming, a second provider, native audio, chat-memory, any `@Tool`, Dockerized Redis, Memurai, TLS, Spring Security, actuator, and springdoc. The React client starts from `specs/frontend/` and does not add routes. The only brownfield playbook is `specs/brownfield/recap.md`.

**Consideration.** A new path, a tool, or a second vendor is still a stop. This recap does not authorize them.

### `.assets/`

#### `chatbot-redis-rag.md`

The long design note: Redis Cloud, the RAG advisor, ingestion, and the React page. Current samples use Boot 4.1.1, `spring-boot-starter-webmvc`, and `spring-ai-vector-store-advisor`. The password sample is `${REDIS_PASSWORD}` with no default. The run block `cd`s into `backend/` before `mvn spring-boot:run`.

**Consideration.** This note is an input. `03-ambiguous.md` and `TECH_STACK.md` win if a sentence here drifts. Do not copy the password into specs, the audit log, metrics, scenario Outputs, or either brochure.

#### `SDD-Structure.txt`

The file map. Specs win when a design note disagrees.

**Consideration.** A new generator file belongs in this map and in `AGENTS.md` together. A brochure does not generate code, but it still belongs on the map so the next agent can find it.

#### `Chatbot-Guidelines.md`

Brochure for the person on the page: why the lab exists, the ten design principles, the turn diagram, and the page manual. It does not add paths. Start steps are repeated in short form. The key and the Redis password are named and not copied.

**Consideration.** If a path, a model id, or a status string changes, edit the contract or the frontend PRD first, then this brochure. Do not let the brochure become a second contract.

#### `SDD-Summary-Report.md`

This file. It judges the tree. It does not generate code.

**Consideration.** Update it when a signed playbook changes the stack. Do not paste a new coverage ratio here until `mvn clean test` has produced it.

### `specs/greenfield/`

These files generate the first backend.

#### `PRD.md`

Single-user RAG chat. Port 8080. Package `com.agenticai.chatbot`. Typed questions and a note that can be stored in the same Redis index. No account and no second vendor. Retrieval is top 4 at 0.55. The seed file must not stop startup. The React client is declared out of this PRD.

**Consideration.** WebSocket, chat-memory, tools, Docker Redis, and TLS stay out of v1 until a new signed playbook names them. This recap does not.

#### `SYSTEM_DESIGN.md`

`ChatbotApplication`, `CorsConfig`, `RagConfig`, `IngestionService`, and `ChatController`. The system prompt tells the model to use retrieved context and not to fabricate facts. `QuestionAnswerAdvisor` uses topK 4 and similarity 0.55. The splitter uses chunk size 400, minimum 100 characters, and keeps separators. The seed is four lines with source `knowledge-base.txt`.

**Consideration.** Do not put `MessageWindowChatMemory` or a `@Tool` beside the advisor. Each ask is one `chatClient.prompt().user(message).call().content()`.

#### `TECH_STACK.md`

The backend allow-list and the running YAML. `OPENAI_API_KEY` and `REDIS_PASSWORD` have no defaults. JaCoCo 0.8.12, line ratio at least 0.80. `spring.data.redis.client-type` is `jedis` because the vector store needs a `JedisConnectionFactory` and Boot would otherwise select Lettuce. Section 4 runs the Boot jar and does not run Redis.

**Consideration.** A dependency that is not on this list is high impact. Do not add a second Redis client. Do not copy the password into this summary.

#### `TESTING_PLAN.md`

`mvn clean test` from `backend/`. Zero failures, no `@Disabled` or `@Ignore`. `IngestionServiceTest` covers the seed, a missing seed, a read failure, and `ingestText`. `ChatControllerTest` covers a blank ask, a chat 200, a blank ingest, a titled ingest, a blank title, CORS, and `RagConfig`. Three failed repairs, then Safe-Stop. The suite must not call OpenAI or Redis Cloud.

**Consideration.** Do not delete a row from this file to make a live cloud call easier. The Gate 4 run is the 12-test measurement in scenario 01.

#### `INSTRUCTIONS.md`

Stage order and the audit record. Append one JSON object per mutation. Hash the upstream markdown. Never store `OPENAI_API_KEY` or `REDIS_PASSWORD`. Coverage fields stay at the last real JaCoCo copy. Do not generate `frontend/**` from these backend instructions.

**Consideration.** Do not rewrite `SDLC_AUDIT_LOG.json` with a tool that reorders history. Append.

#### `ORCHESTRATION_MANIFEST.md`

Stages 1 through 7. Gate 2 is the human line in `GATE2_APPROVAL.txt`. Gate 3 is 3A, then 3B, then 3C, all present before tests. Gate 4 is the Maven bar. Stage 7 sets `stage7_epoch_ms` only when that stage finishes. Section 6 says the React client starts after Gate 4 and is not a brownfield playbook.

**Consideration.** The opening paragraph says frontend work is outside this graph. Section 6 and `AGENTS.md` still require the client after Gate 4, on the HTTP contract. The build followed that later rule. Gate 6 records the image build and does not claim the container was started.

### `specs/domain/`

#### `glossary.md`

Turn, reply, feed, chunk, index, retrieval, seed, source, Redis Cloud, and design note. A turn is one `POST /api/chat`. The server does not keep earlier turns.

**Consideration.** Do not invent a second word for the Redis key prefix or for a conversation id. There is no conversation id in v1.

### `specs/contracts/`

#### `http.md`

The wire contract. Same paths and fields as the PRD. Blank ask: 400 and an empty body. Blank ingest: 400 and `{"error":"Content is required"}`. Success ingest uses `status`, `source`, and `chunks`. Response bodies must not contain the API key or the Redis password.

**Consideration.** Adding a path or a field is a re-plan, not a client convenience.

### `specs/brownfield/`

#### `recap.md`

This documentation playbook. It tells an agent how to write `.assets/SDD-Summary-Report.md` and `.assets/Chatbot-Guidelines.md` from this repo's specs, using the sibling reports only as section order. It forbids copying that lab's socket, database, tools, secrets, and coverage numbers.

**Consideration.** A later product change is a new numbered playbook and a new human signature. Do not stretch this file into a Java change.

### `specs/scenarios/`

Evaluation indexes. They do not generate code.

#### `01-greenfield.md`

The from-scratch path. Outputs record the Gate 4 run at 2026-12-11T18:08:44Z (12 tests, ratio 0.9545454545454546), the root aggregator pom, `client-type: jedis`, the operator smoke, the frontend tree as work outside the backend graph, and image `chatbot-redis-rag:1.0.0` built at 2026-12-12T01:17:35Z. The container was not started. The git tag `gate2-approved` was not created.

**Consideration.** Do not paste a later smoke over the Gate 4 ratio. They are different measurements. Do not mark Stage 7 done while `stage7_epoch_ms` is null.

#### `02-brownfield.md`

Names `recap.md` as the documentation playbook. Outputs name the two brochures. No new test run belongs in this file until a command was actually run.

**Consideration.** Jedis, the root pom, and `frontend/` were greenfield or frontend-spec work. Do not reclassify them as extra playbooks.

#### `03-ambiguous.md`

Written picks: Redis Cloud, TLS off, password with no default, Boot 4.1.1 and Spring AI 2.0.1, the webmvc starter and `spring-ai-vector-store-advisor`, JaCoCo, HTTP not WebSocket, no chat-memory and no tools, CORS plus a direct `API_BASE`, and `client-type: jedis`.

**Consideration.** An option table without a v1 pick will be implemented as whichever option the agent prefers. This file has a pick.

### `specs/frontend/`

#### `specs/frontend/PRD.md`

One page. Welcome line, ask, and **Feed Redis Knowledge**. Posts go to `http://localhost:8080/api`. Send is disabled when the composer is blank. The backend-down line names `http://localhost:8080`. Ingest failure starts with `Error` and must not use the success color or icon.

**Consideration.** The client must not add a route. A local error string is not a new JSON field.

#### `DESIGN.md`

One glass panel on a fixed Unsplash hero, dark overlay, header with **Redis Vector Connected**, a drawer, a scrolling transcript, and a composer. User bubbles are indigo. Assistant bubbles are slate. Success is emerald with a check. Failure is rose with an X.

**Consideration.** A second page, a thread sidebar, or a microphone breaks this file even if the two posts still work.

#### `specs/frontend/TECH_STACK.md`

Node.js 24, React 19, TypeScript 5, Vite, Tailwind CSS 4, and the allow-list `lucide-react`, `tailwindcss`, `@tailwindcss/vite`. Dev server port 5173. No proxy. No frontend coverage percentage.

**Consideration.** Do not add socket.io, a markdown package, or an auth library. Exact pins live in `frontend/package.json`. The template's TypeScript pin is newer than the "TypeScript 5" line. This playbook does not change it.

#### `specs/frontend/TESTING_PLAN.md`

Manual checks in a browser. Welcome line, disabled Send, a reply when the backend is up, the backend-down line, the drawer, disabled Store, an emerald success line, and a rose error with an X. No coverage percentage.

**Consideration.** Do not invent a frontend coverage gate to mirror JaCoCo.

### `.cursor/rules/`

Markdown with YAML frontmatter. The extension is `.mdc`.

#### `00-lifecycle.mdc`

`alwaysApply`. Short form of `AGENTS.md`: Gate 2, stage order, three retries, no invented coverage, no secrets in lineage. The client does not change the HTTP contract.

**Consideration.** This file is in force on every chat. A brochure cannot quietly add a path.

#### `10-backend-java.mdc`

Applies to `backend/**`. Restates Boot 4.1.1, the Redis vector starter, `QuestionAnswerAdvisor`, and the ban on chat-memory and `@Tool`.

**Consideration.** A frontend edit does not load this contract. `AGENTS.md` still blocks a new route at the repo root.

#### `20-frontend-react.mdc`

Applies to frontend TypeScript. The client uses `fetch` against `API_BASE` and does not add routes or a Vite proxy.

**Consideration.** The rule is a pointer. Versions and layout live in the frontend specs.

### Skill

#### `.cursor/skills/chatbot-sdlc/SKILL.md`

Opt-in checklist (`disable-model-invocation`). When attached, the agent re-reads `AGENTS.md`, the file map, and the greenfield instructions, then obeys Gate 2. It does not create `frontend/src/**` during the Java stages.

**Consideration.** The skill is not a second product spec. If it and `PRD.md` diverge, `PRD.md` wins and the skill should be corrected.

## 3. Important considerations

1. Separate files that generate code from files that only judge it.
2. Put the human gate in a file the agent can read, with the line `[APPROVED: …]`, before functional Java.
3. One public contract. The page does not invent a path, and a brochure does not add one.
4. Name dependencies. An unlisted library is a stop.
5. Record ambiguous phrases as a pick. Do not emit a local Redis container "for later."
6. Copy measurements. Do not estimate coverage or claim the container was started. The Gate 4 ratio is 0.9545454545454546.
7. Keep secrets in the property placeholder. Lineage names `OPENAI_API_KEY` and `REDIS_PASSWORD`. It does not copy their values or a credentialed `redis://` URI.
8. Keep agent instructions shorter than the product spec, and point at it.
9. When `PRD.md` or `SYSTEM_DESIGN.md` changes mid-run, go back to Stage 1.
10. Set `spring.data.redis.client-type` to `jedis`. Both clients are on the classpath. Boot selects Lettuce when the property is unset, and the vector store then fails.
11. Open the page at `http://localhost:5173`. CORS allows that origin. `http://127.0.0.1:5173` is a different origin.
12. The shell that starts Maven must already see `OPENAI_API_KEY` and `REDIS_PASSWORD`. A user-level variable is invisible to a process that started earlier, including an editor that then opens terminals.

## 4. Naming conventions here, and how other projects name the same ideas

This repo uses role names in `ALL_CAPS` for the first build. The one brownfield file is a single kebab-case name because it is not a sequence of product changes.

| File | What it holds |
| --- | --- |
| `PRD.md` | What the user and the two posts do |
| `SYSTEM_DESIGN.md` | Advisor, ingestion, and the controller |
| `TECH_STACK.md` | Versions and the dependency allow-list |
| `TESTING_PLAN.md` | Cases and the command |
| `INSTRUCTIONS.md` | How the agent logs and what it must not do |
| `ORCHESTRATION_MANIFEST.md` | Stages and gates |
| `DESIGN.md` | Visual spec for the one page |
| `glossary.md` | Shared language |
| `http.md` | Paths and JSON fields |
| `recap.md` | How to write the two brochures |
| `01-greenfield.md` | The scenario, not a task list |
| `03-ambiguous.md` | Options, the v1 pick, and the halt |
| `00-lifecycle.mdc` | The agent rule that loads on every chat |
| `AGENTS.md` | Entry point at the repo root |
| `SKILL.md` | Entry point inside one skill folder |
| `SDD-Structure.txt` | The control tree. It wins until a human edits it |

Variations used by other documentation practices. These are naming habits, not a requirement to rename this repo.

### GitHub Spec Kit

`specs/<feature>/spec.md`, `plan.md`, `tasks.md`, sometimes `constitution.md`. This repo splits that trio into `PRD`, `SYSTEM_DESIGN`, `TECH_STACK`, and the manifest. It does not keep a `tasks.md`. A playbook is the closest thing to a task, and it still needs a signature before code.

### AWS Kiro-style specs

`.kiro/specs/<feature>/requirements.md`, `design.md`, `tasks.md`. `requirements.md` corresponds to `PRD.md`. `design.md` folds together what this repo keeps apart as `SYSTEM_DESIGN.md` and `TECH_STACK.md`.

### BMAD and similar agile agent kits

`prd.md`, `architecture.md`, and one file per user story. Names are lowercase. This repo uses one documentation playbook instead of a story file. A product change would be the next numbered file, not a rename of `recap.md`.

### arc42

Numbered sections in one book, from goals through glossary. This repo numbers the greenfield scenario. Quality goals live in the PRD and the manifest. There is no latency number. Retrieval width is the control: top 4 at 0.55.

### Architecture Decision Records

`docs/adr/0001-short-title.md`. Each file is one decision. This repo's `03-ambiguous.md` is the decision log. `GATE2_APPROVAL.txt` is a signature, not an ADR. `recap.md` is a writing procedure, not an ADR.

### Diátaxis

Tutorials, how-to, reference, explanation. `README.md` is the how-to for the key, the Redis password, and the two processes. `Chatbot-Guidelines.md` is the how-to for the page. `TECH_STACK.md` and `http.md` are reference. `SYSTEM_DESIGN.md` is explanation plus reference. There is no tutorial folder.

### C4

Context, container, component, code. The container picture is `SYSTEM_DESIGN.md` plus the ports in `TECH_STACK.md`: the page on 5173, the service on 8080, and Redis Cloud. No local database container. A larger estate would split those levels into their own files.

### Contract-first HTTP

The path list is the spec and a long design note is optional. This repo is dual: `PRD.md` and `http.md` must match. Retrieval width, chunk size, and the seed-file failure mode do not fit a JSON schema cleanly, which is why `SYSTEM_DESIGN.md` exists.

### Agent entrypoints

`AGENTS.md` at the root and `SKILL.md` in `.cursor/skills/chatbot-sdlc/`. Cursor rules use `.mdc` and YAML frontmatter (`description`, `globs`, `alwaysApply`). `.md` is for humans and generators. `.mdc` is for the editor to load on a glob.

### What to keep stable in this repo

Do not rename `PRD.md` or `http.md` without a re-plan. The gates cite these paths. A new product playbook should be the next number and a kebab-case verb phrase, and it needs a human signature before code. A new decision that is not a task belongs in `specs/scenarios/`, not in a new `tasks.md`.

## 5. Common issues and what to do

| Issue | What to do |
| --- | --- |
| The agent starts writing Java before anyone has approved the design. | Refuse until `GATE2_APPROVAL.txt` has a line `[APPROVED: …]`. Specs, rules, and Docker files may exist before that line. |
| A new library is small and not on the allow-list. | Stop. Do not add the dependency first. |
| Someone asks for WebSocket, STOMP, SSE, token streaming, chat-memory, a `@Tool`, Docker Redis, Memurai, or TLS. | Record the refusal. The v1 pick is HTTP, Redis Cloud, Jedis, and TLS off. |
| Scenario Outputs quote a coverage ratio that JaCoCo did not produce. | Copy the line counts from `backend/target/site/jacoco/jacoco.csv` after `mvn clean test`. The 2026-12-11T18:08:44Z sum is 63 covered and 3 missed. If the csv is missing, run the tests. Do not invent the ratio. |
| The audit log contains an API key, a Redis password, or a credentialed `redis://` URI. | Redact the value. Name `OPENAI_API_KEY` or `REDIS_PASSWORD` only. Append a note that does not repeat the value. |
| Rewriting `SDLC_AUDIT_LOG.json` reorders keys. | Append with a precise edit before the closing bracket. |
| `mvn clean test` fails. | Fix the code. Do not add `@Disabled` or `@Ignore`. Stop after three failed repairs. Do not lower the 0.80 bar. |
| `mvn spring-boot:run` says no plugin has the prefix `spring-boot`. | Run it from the repo root, which has the aggregator `pom.xml`, or from `backend/`. |
| Startup fails with `JedisConnectionFactory` not found. | Keep `spring.data.redis.client-type: jedis`. Do not add another Redis client dependency. |
| A `.env` file is present and the process still has no key. | The app does not load `.env`. Export the variables in the shell. `.gitignore` ignores `.env`. Do not add a dotenv library. |
| Startup fails with `WRONGPASS`. | The shell's `REDIS_PASSWORD` is not the one Redis expects. Refresh it from the user environment in that same shell. A new terminal opened by an editor that is already running still inherits the editor's old environment. Do not print the value. Do not put a default in `application.yml`. |
| Startup fails with OpenAI 429 while creating the index. | The key is present and the account has no credits. Creating `chatbot-rag-idx` calls the embeddings API to learn the vector size. Add credits, then start again. |
| The backend starts and a live ask fails. | Confirm that shell has `OPENAI_API_KEY` and `REDIS_PASSWORD`. Do not print either value. A server error body must not contain them. |
| Port 8080 is already in use. | A previous `mvn spring-boot:run` is still listening. Stop that process before starting another. |
| The page on `http://127.0.0.1:5173` cannot call the API. | Open `http://localhost:5173`. CORS allows that origin only. |
| The assistant line says it cannot reach `http://localhost:8080`. | Start the backend, then send again. |
| Ingest shows a rose line and an X. | The store call failed. The error string starts with `Error`. Do not restyle it as the emerald success line. |
| The container is described as running. | Image `chatbot-redis-rag:1.0.0` was built at 2026-12-12T01:17:35Z. The container was not started. Port 8080 is the Maven process. |
| Two specs disagree on a path or a JSON field. | Re-plan to Stage 1 if `PRD.md` or `SYSTEM_DESIGN.md` changed. Otherwise treat `http.md` and the PRD as the contract and fix the drift before more code. |

## 6. Short reading order

| If you want | Read |
| --- | --- |
| A first look | `AGENTS.md`, then `README.md`, then this file |
| How to use the page | `.assets/Chatbot-Guidelines.md` |
| Why the API is shaped this way | `specs/greenfield/PRD.md` and `specs/contracts/http.md` |
| Why retrieval is shaped this way | `specs/greenfield/SYSTEM_DESIGN.md` |
| What may be installed | `specs/greenfield/TECH_STACK.md` and `specs/frontend/TECH_STACK.md` |
| What "done" means | The two `TESTING_PLAN.md` files and `ORCHESTRATION_MANIFEST.md` |
| What was refused | `specs/scenarios/03-ambiguous.md` |
| How these brochures were written | `specs/brownfield/recap.md` |
| What the agent must log | `specs/greenfield/INSTRUCTIONS.md` |
