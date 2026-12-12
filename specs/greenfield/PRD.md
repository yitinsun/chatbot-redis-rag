# Product Requirement Document (PRD): Redis RAG chatbot

## 1. Executive summary

Build a single-user chatbot that answers from a Redis vector knowledge base. The person types a question. The assistant embeds the question, retrieves the top matching chunks, and returns one complete reply. The person can also paste a note and store it in the same index. v1 is one Spring MVC service and, later, one React page. There is no account and no second model vendor.

The design input is `.assets/chatbot-redis-rag.md`. The file map is `.assets/SDD-Structure.txt`. Closed conflicts are in `specs/scenarios/03-ambiguous.md`.

**Out of v1 (re-plan or a signed brownfield playbook if requested later):** WebSocket, STOMP, Server-Sent Events, token streaming, chat-memory, any `@Tool`, Dockerized Redis, Memurai, TLS to Redis, a second model vendor, native audio, accounts, Spring Security.

## 2. Functional requirements

### 2.1 Service

* **Port:** **8080**. Application name `chatbot-redis-rag`.
* **Package:** `com.agenticai.chatbot`.
* CORS allows origin `http://localhost:5173` on `/api/**`, methods `GET`, `POST`, `OPTIONS`, any header.
* Redis is Redis Cloud with RediSearch. The process does not start Redis.

### 2.2 Ask

* **Request:** `POST /api/chat` with `{ "message": "..." }`.
* Blank or missing `message` is **400** with an empty body. The model is not called.
* A non-blank message is one turn. The server does not remember earlier turns.
* The reply is **200** `{ "reply": "...", "timestamp": "<ISO-8601>" }`.
* Retrieval uses the Redis index `chatbot-rag-idx`, top **4** chunks, similarity threshold **0.55**.
* The system prompt is the text in `SYSTEM_DESIGN.md`. The model is `gpt-4o-mini` at temperature **0.3**.

### 2.3 Feed knowledge

* **Request:** `POST /api/documents/ingest` with `{ "title": "...", "content": "..." }`.
* Blank or missing `content` is **400** `{ "error": "Content is required" }`. Nothing is embedded.
* A blank or missing `title` becomes `user-note-<epochMillis>`.
* Success is **200** `{ "status": "indexed", "source": "<title or generated name>", "chunks": <count> }`.
* Text is split with chunk size **400**, minimum chunk size **100** characters, separators kept. Chunks are embedded with `text-embedding-3-small` and stored under prefix `doc:`.

### 2.4 Seed document

* On startup, if `classpath:docs/knowledge-base.txt` exists, index it with source metadata `knowledge-base.txt`.
* A missing file or an indexing error is logged and does not stop the process.
* The seed text is the four lines in `SYSTEM_DESIGN.md`.

### 2.5 Failures

* A blank ask or a blank ingest is the only specified HTTP error.
* A model or Redis failure during a live request may surface as a server error. The response body must not contain `OPENAI_API_KEY` or `REDIS_PASSWORD`.
* Tests never call OpenAI or Redis Cloud.

## 3. Non-functional requirements

* Ask and ingest are request-response JSON. The contract is `specs/contracts/http.md`.
* `initialize-schema` is true so the RediSearch index is created on startup.
* v1 does not define a latency number. Retrieval width is top 4 at threshold 0.55.
* Tests in `TESTING_PLAN.md` must pass without a live model key and without the cloud database.

## 4. Technical grounding

* **Runtime:** Java 21.
* **Module:** `backend/` (Maven, Spring Boot 4.1.1, Spring AI 2.0.1, servlet MVC).
* **Store:** Redis Cloud vector index. Not chat memory.
* **Contract:** `specs/contracts/http.md` names the same paths and fields as this file.
* Do not generate `frontend/` from this PRD.
