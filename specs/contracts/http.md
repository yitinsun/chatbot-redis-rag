# HTTP contract: `/api`

Port **8080**. JSON bodies, `Content-Type: application/json`. The same paths and fields are in `specs/greenfield/PRD.md`. The file map is `.assets/SDD-Structure.txt`.

CORS: origin `http://localhost:5173`, mapping `/api/**`, methods `GET`, `POST`, `OPTIONS`.

No WebSocket, no SSE, no token stream.

## 1. Client to server

### 1.1 `POST /api/chat`

```json
{ "message": "What is the SLA?" }
```

| Field | Rule |
| --- | --- |
| `message` | Required string. Blank or missing → **400** and an empty body. |

### 1.2 `POST /api/documents/ingest`

```json
{ "title": "Q4 notes", "content": "Severity-1 response time is 15 minutes." }
```

| Field | Rule |
| --- | --- |
| `content` | Required string. Blank or missing → **400** `{"error":"Content is required"}`. |
| `title` | Optional. Blank or missing → server sets `user-note-<epochMillis>`. |

## 2. Server to client

### 2.1 Chat success — **200**

```json
{ "reply": "...", "timestamp": "2026-12-11T17:45:00Z" }
```

`timestamp` is ISO-8601 from `Instant.now()`. `reply` is the full model text. There is no partial token field.

### 2.2 Ingest success — **200**

```json
{ "status": "indexed", "source": "Q4 notes", "chunks": 1 }
```

`status` is the literal `indexed`. `chunks` is the number of pieces stored. `source` is the title that was stored.

### 2.3 Ingest rejection — **400**

```json
{ "error": "Content is required" }
```

That string is exact. Do not add a second error code field in v1.

## 3. Orders that must hold

1. A blank `message` does not call the chat model.
2. A blank `content` does not call the embedding path.
3. Chat does not read prior HTTP calls. There is no conversation id.
4. Response bodies must not contain `OPENAI_API_KEY` or `REDIS_PASSWORD`.
