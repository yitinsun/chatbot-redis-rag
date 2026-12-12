# Glossary

Shared names for the backend and the React client. Paths and JSON fields are defined in `specs/greenfield/PRD.md` and `specs/contracts/http.md`.

| Term | Meaning |
| --- | --- |
| Turn | One `POST /api/chat`. The server does not keep earlier turns. |
| Reply | The `reply` string on a **200** chat response. One complete answer, not a token stream. |
| Feed | `POST /api/documents/ingest`. Stores chunked text in the Redis vector index. |
| Chunk | A piece of a note after the token splitter (size 400, minimum 100 characters, separators kept). |
| Index | RediSearch index `chatbot-rag-idx`. Keys use prefix `doc:`. |
| Retrieval | Embed the question, take the top **4** chunks at similarity **≥ 0.55**, then call `gpt-4o-mini`. |
| Seed | `classpath:docs/knowledge-base.txt`, metadata `source` = `knowledge-base.txt`, loaded at startup when the file exists. |
| Source | The `source` metadata and the ingest response field. A blank title becomes `user-note-<epochMillis>`. |
| Redis Cloud | The public endpoint in `TECH_STACK.md`. Not a local Docker Redis and not Memurai. TLS is off. |
| Design note | `.assets/chatbot-redis-rag.md`. Not binding where `specs/scenarios/03-ambiguous.md` picks the other option. |
