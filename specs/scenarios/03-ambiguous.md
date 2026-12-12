# Ambiguous requirements — decisions

Intent: `.assets/chatbot-redis-rag.md` is the only design note. A few lines in it disagree with Spring AI 2.0.1 or with the secret rule. This file records the options, the v1 pick, and the risk. It does not assign implementation tasks. New HTTP paths stay halted until a human signature.

Lifecycle: `REQUIREMENTS` / `REPLAN` → append `SDLC_AUDIT_LOG.json`. The file map is `.assets/SDD-Structure.txt`.

---

## Where Redis runs

**Conflict:** a Windows machine has no RediSearch in a plain Redis port. The note also says "without Docker."

| Option | Risk |
| --- | --- |
| A. Docker `redis/redis-stack` | Matches RediSearch. Contradicts the no-Docker line. |
| B. Memurai or Redis OSS on Windows | No vector index. Spring AI cannot create `chatbot-rag-idx`. |
| C. Redis Cloud free database, public endpoint | RediSearch without a local container. |

**v1 pick: C.** Host `stelliform-impartial-belief-26397.db.redis.io`, port `11238`, username `default`. Compose must not start Redis.

---

## TLS

**Conflict:** some public Redis endpoints expect `rediss://`. The note's endpoint is `redis://`.

**v1 pick:** TLS off. Free Redis Cloud plans do not offer TLS. Do not set `spring.data.redis.ssl.enabled`.

---

## Redis client

**Conflict:** `RedisVectorStore` is built from a `JedisConnectionFactory`. `spring-ai-starter-vector-store-redis` also brings Lettuce. With both clients on the classpath and `spring.data.redis.client-type` unset, Boot creates a Lettuce connection and startup fails before the index exists.

**v1 pick:** `spring.data.redis.client-type: jedis`. Do not add a Redis client dependency beyond that starter. TLS stays off.

---

## Password in the design note

**Conflict:** an earlier copy of the note put `REDIS_PASSWORD` in `application.yml` as a default and printed a `redis://` URI that contained it. That value has been removed.

**v1 pick:** `${REDIS_PASSWORD}` with no default. Specs, the design note, the audit log, metrics, and scenario Outputs name the variable and do not copy the value or a credentialed URI. Host and port may keep the defaults above.

---

## Boot and the advisor artifact

**Conflict:** an earlier draft of the note used Spring Boot 3.4.3, `spring-boot-starter-web`, and `spring-ai-advisors-vector-store`.

**v1 pick:** Spring Boot **4.1.1**, Spring AI **2.0.1**, `spring-boot-starter-webmvc`, `spring-ai-vector-store-advisor`. The note's current samples already say this. Do not revert them.

---

## Tests and JaCoCo

**Conflict:** the note's `pom.xml` has no test starter and no coverage plugin. The lifecycle bar is 80% line coverage.

**v1 pick:** add `spring-boot-starter-test` and JaCoCo **0.8.12** with line ratio ≥ **0.80**. Mandatory classes are `IngestionServiceTest` and `ChatControllerTest`. They use doubles.

---

## Transport

**Conflict:** the sibling lab is a WebSocket. This note is JSON over HTTP. The page calls `http://localhost:8080/api` directly.

**v1 pick:** `POST /api/chat` and `POST /api/documents/ingest` as in `specs/contracts/http.md`. CORS origin `http://localhost:5173`. No WebSocket, no STOMP, no SSE, no Vite proxy, no token stream.

---

## Memory and tools

**Vague phrase:** a chatbot often keeps a window of turns, and the sibling lab has fact tools.

**v1 pick:** no chat-memory and no `@Tool`. Each ask is one message. Redis stores vectors only.

---

## Browser calls

**Conflict:** CORS plus a direct `API_BASE`, versus a Vite proxy and no CORS filter.

**v1 pick:** `CorsConfig` and `API_BASE` = `http://localhost:8080/api`, as the note's `App.tsx` writes it.

---

## Orchestration runtime

**v1 pick:** Cursor agent + `specs/greenfield/ORCHESTRATION_MANIFEST.md` + `GATE2_APPROVAL.txt` + append-only `SDLC_AUDIT_LOG.json` / `SDLC_METRICS.json`. Not a graph runtime inside the Spring process.

---

## Follow-through not taken

A local Redis container, TLS, a chat-memory window, and a WebSocket were considered. They contradict the v1 picks above. Not part of greenfield. `specs/brownfield/recap.md` only writes the two brochures. A product playbook still needs a new human signature.
