# Redis RAG chatbot — guidelines

Brochure for the person on the page and for anyone reviewing the lab.
It states why the chat exists, the rules the design follows, and how to
use the page. It does not add paths, ports, or model ids. Those stay in
`.assets/SDD-Structure.txt` and `specs/`. The writing rules are
`specs/brownfield/recap.md`.

## Contents

1. [Business purpose](#1-business-purpose)
2. [Design principles](#2-design-principles)
3. [How one turn is answered](#3-how-one-turn-is-answered)
4. [User manual](#4-user-manual)
5. [What this version does not do](#5-what-this-version-does-not-do)

## 1. Business purpose

One person types questions. The assistant answers from a Redis vector
index: it embeds the question, retrieves the closest notes, and returns
one complete reply. The same person can paste a new note into that index.

v1 is one Spring MVC service and one React page. There is no account and
no second model vendor. The wire is JSON over HTTP. The server does not
remember earlier turns.

### Who it is for

| Reader | What they use the lab for |
| --- | --- |
| The person on the page | Ask a question, read one reply, and feed a note into Redis. |
| Someone running the lab | Start the backend and the page. Set `OPENAI_API_KEY` and `REDIS_PASSWORD`. |
| Someone reviewing the design | The two posts, top-4 retrieval, the seed file, and the glass page. |

### What a turn does

| Action | What you get |
| --- | --- |
| Ask, backend up | Your line, then one assistant `reply` and a timestamp. |
| Ask, blank composer | Send stays disabled. Nothing is posted. |
| Ask, backend down | One assistant line that names `http://localhost:8080`. |
| Feed a note | An emerald line with the chunk count and the source name. |
| Feed while the backend is down | A rose line that starts with `Error`, and an X icon. |

A blank ask, if it were posted, is HTTP 400 with an empty body. A blank
note is HTTP 400 `{"error":"Content is required"}`. The page disables
those buttons instead of sending them.

## 2. Design principles

1. **Two posts, one contract.** `POST /api/chat` and
   `POST /api/documents/ingest`. No WebSocket, STOMP, Server-Sent Events,
   or token stream.
2. **One complete reply.** The page waits for `{ "reply", "timestamp" }`.
   It does not render partial tokens.
3. **Redis stores vectors only.** There is no chat-memory window and no
   `@Tool`. Each ask is one message.
4. **A narrow retrieval.** The top 4 chunks at similarity 0.55, from
   index `chatbot-rag-idx`, prefix `doc:`.
5. **Do not fabricate.** The system prompt tells the model to use the
   retrieved context and to say what it knows when the context does not
   contain the answer.
6. **The seed must not stop startup.** `docs/knowledge-base.txt` is
   indexed when it is present. A missing file or an indexing error is
   logged, and the process continues.
7. **The browser calls the API directly.** `API_BASE` is
   `http://localhost:8080/api`. There is no Vite proxy. CORS allows
   `http://localhost:5173`.
8. **Redis Cloud, Jedis, TLS off.** The service does not start Redis.
   `spring.data.redis.client-type` is `jedis`.
9. **One page, no account.** No login, no voice control, no
   conversation-id field, and no second route.
10. **Tests do not call OpenAI or Redis Cloud.** Backend tests use
    doubles. `mvn clean test` from `backend/` is the gate. The client has
    no coverage percentage.

## 3. How one turn is answered

```mermaid
flowchart TD
  ask[Typed question] --> blank{Blank?}
  blank -->|yes| disabled[Send stays disabled]
  blank -->|no| post[POST /api/chat]
  post -->|network or non-OK| down[Assistant line names localhost:8080]
  post --> embed[Embed the question]
  embed --> search[Top 4 chunks at similarity 0.55]
  search --> chat[gpt-4o-mini, one complete reply]
  chat --> ok["200 reply and timestamp"]
```

Feeding a note is a separate call. The page posts `{ "title", "content" }`
to `/api/documents/ingest`. Blank content is refused. A blank title is
stored as `user-note-<epochMillis>`. Text is split at chunk size 400,
minimum 100 characters, with separators kept, then embedded with
`text-embedding-3-small`.

The live models, from `specs/greenfield/TECH_STACK.md`:

| Role | Model id | Notes |
| --- | --- | --- |
| Chat | `gpt-4o-mini` | Temperature 0.3. Property `OPENAI_API_KEY`. |
| Embeddings | `text-embedding-3-small` | Used for the question and for stored chunks. |

Creating the index on startup also calls the embeddings API once, to
learn the vector size. That call needs the same key and a funded account.

| HTTP result | What the page shows |
| --- | --- |
| Chat 200 | The `reply` text and a short local time. |
| Chat 400 | Not sent by the page. Send is disabled when the box is blank. |
| Chat failed | Unable to reach the Spring AI backend at `http://localhost:8080`. Please ensure Spring Boot and Redis are running. |
| Ingest 200 | `Indexed <chunks> vector chunk(s) into Redis under "<source>".` |
| Ingest 400 | Not sent when the body is blank. Store stays disabled. |
| Ingest failed | `Error indexing document into Redis Vector Store.` in rose, with an X. |

A model or Redis failure during a live request may be a server error.
The body must not contain `OPENAI_API_KEY` or `REDIS_PASSWORD`.

### Where the pieces sit

```mermaid
flowchart LR
  page[Page :5173] --> api[chatbot-redis-rag :8080]
  api --> openai[OpenAI]
  api --> redis[(Redis Cloud)]
```

The page does not talk through a Vite proxy. It calls
`http://localhost:8080/api`. Redis is the cloud database named in
`TECH_STACK.md`. Compose must not start a second Redis. Java reads
`REDIS_HOST`, `REDIS_PORT`, `REDIS_USERNAME`, and `REDIS_PASSWORD`.
Do not copy the password into notes, tickets, or the audit log.

## 4. User manual

### 4.1 Before you open the page

Follow `README.md` for the variables and the start commands. In short:

1. Set `OPENAI_API_KEY` for your user account. Set `REDIS_PASSWORD` to
   the Redis Cloud password, and `REDIS_USERNAME` to `default`. Open a
   new terminal only after the editor itself has been restarted, or
   assign the user-environment values again in that same shell. A
   process that is already running does not see a variable you set
   afterwards. Do not print the values.
2. Do not paste the key or the password into chat, YAML, Java, the audit
   log, or this file. The running YAML has no default for either one.
   The design note currently embeds the password. Specs win: do not
   copy it from there into a new file.
3. From `backend/`, or from the repo root, start the service with
   `mvn spring-boot:run`. Both directories have a Spring Boot plugin.
   Wait until the log says `Started ChatbotApplication`. The seed load
   logs `Loaded initial knowledge base into Redis Vector Store.`
4. From `frontend/`, run `npm install` once if `node_modules` is missing,
   then `npm run dev`.
5. Open `http://localhost:5173`. Do not use `http://127.0.0.1:5173`.
   CORS allows the `localhost` origin only.

Stop the backend and the Vite process with Ctrl+C in their terminals.
Stopping them does not stop Redis Cloud.

### 4.2 How the screen is organized

One glass panel on a fixed earth-from-space background. No login wall.

1. Header: title `Spring AI RAG Assistant`, badge `Redis Vector
   Connected`, and the line `Retrieval-Augmented Generation • Spring
   Boot + Redis Stack`. On the right, **Feed Redis Knowledge**.
2. A transcript that grows downward. The first assistant line is `Hello! I am your Spring AI + Redis Vector RAG Assistant. Ask me anything about your indexed knowledge base, or add new knowledge using the "Feed Redis" button above.`
   Your lines sit on the right. Assistant lines sit on the left. Each
   line shows a short local time.
3. A composer. Placeholder: `Ask a question grounded in your Redis
   Vector knowledge base...` The **Send** button is disabled when the
   box is blank or a request is in flight.

The knowledge drawer, when open, is titled `Add Real-Time Data to Redis
Vector Store`. Title placeholder: `Document title (e.g., Q4 Release
Notes)`. Body placeholder: `Paste facts, policies, or updates here to
embed into Redis...` Idle hint: `Chunks are embedded automatically via
Spring AI EmbeddingModel.` Submit label: `Store in Redis`, or
`Embedding...` while the request runs.

### 4.3 Asking

1. Type a question and press Send.
2. While the request is in flight the transcript shows `Retrieving
   vector context from Redis & generating response...`.
3. The assistant bubble then shows the `reply` from the server.
4. A blank message is not sent. The draft stays.

The server does not use the previous question. Ask a complete question
each time.

### 4.4 Feeding a note

1. Open **Feed Redis Knowledge**.
2. Type a title, or leave it blank. A blank title is stored under a
   generated `user-note-<epochMillis>` name.
3. Paste the note. Store stays disabled until the body has text.
4. Press **Store in Redis**.
5. Success is emerald, with a check, and the indexed-chunk sentence.
   Failure is rose, with an X, and the sentence that starts with
   `Error`.

### 4.5 When the page looks stuck

| What you see | What to do |
| --- | --- |
| Unable to reach the Spring AI backend at `http://localhost:8080`. Please ensure Spring Boot and Redis are running. | Start the backend, then send again. |
| Rose ingest line and an X | The store call did not succeed. Confirm the backend is up, then submit again. |
| Maven says `WRONGPASS` | That shell's `REDIS_PASSWORD` is stale. Refresh it from the user environment in the same shell. Do not print it. |
| Maven says no `JedisConnectionFactory` | `application.yml` must keep `client-type: jedis`. |
| The log says OpenAI 429 and no credits | Add credits for that key's organization, then start the backend again. Index creation needs one embeddings call. |
| Port 8080 already in use | Stop the backend that is already listening, then start one process. |
| The page was opened at `127.0.0.1` | Use `http://localhost:5173` so the origin matches CORS. |

## 5. What this version does not do

- No login, no accounts, and no Spring Security.
- No WebSocket, STOMP, Server-Sent Events, token streaming, or voice.
- No chat-memory and no `@Tool`.
- No second model vendor. The live chat model stays `gpt-4o-mini`.
- No Docker Redis, Memurai, or TLS to Redis.
- No numeric latency gate. Retrieval width is the control.
- Image `chatbot-redis-rag:1.0.0` was built on 2026-12-12. The container was not started. Port 8080 is the Maven process.

Paths and fields: `specs/contracts/http.md`. Page behavior:
`specs/frontend/PRD.md` and `specs/frontend/DESIGN.md`.
