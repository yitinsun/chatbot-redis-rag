# System design: MVC service and Redis retrieval

The file map is `.assets/SDD-Structure.txt`. Product rules are `PRD.md`. The wire is `specs/contracts/http.md`.

## 1. Module layout

```text
backend/
├── pom.xml
└── src/main/
    ├── java/com/agenticai/chatbot/
    │   ├── ChatbotApplication.java
    │   ├── config/RagConfig.java
    │   ├── config/CorsConfig.java
    │   ├── controller/ChatController.java
    │   └── service/IngestionService.java
    └── resources/
        ├── application.yml
        └── docs/knowledge-base.txt
```

Tests live under `backend/src/test/java/com/agenticai/chatbot/` as named in `TESTING_PLAN.md`.

## 2. Type names from the design note

| Design note | v1 type | Role |
| --- | --- | --- |
| `ChatbotApplication` | same | `SpringApplication.run` |
| `RagConfig` | same | `ChatClient` bean plus `QuestionAnswerAdvisor` |
| `CorsConfig` | same | `/api/**` CORS |
| `ChatController` | same | `/api/chat` and `/api/documents/ingest` |
| `IngestionService` | same | seed load and `ingestText` |

Do not add a WebSocket handler, a sentence buffer, or a chat-memory advisor.

## 3. Redis vector store

Auto-configured `RedisVectorStore` from `spring-ai-starter-vector-store-redis`. Connection properties are in `TECH_STACK.md`.

| Setting | Value |
| --- | --- |
| Index | `chatbot-rag-idx` |
| Prefix | `doc:` |
| `initialize-schema` | `true` |
| TLS | off |

## 4. RAG advisor

`RagConfig` exposes one `ChatClient` bean:

* Default system text:

```text
You are an intelligent, helpful AI assistant backed by a live knowledge base.
Answer the user's question accurately using the retrieved context provided.
If the answer is not present in the retrieved context, clearly state what you know
and avoid fabricating facts. Keep responses clear, well-structured, and natural.
```

* `QuestionAnswerAdvisor.builder(vectorStore)` with `SearchRequest` topK **4** and similarityThreshold **0.55**.
* Each `/api/chat` call is `chatClient.prompt().user(message).call().content()`. No advisor is added per request beyond the default.

## 5. Ingestion

`IngestionService` takes `VectorStore`.

* `@PostConstruct` reads `classpath:docs/knowledge-base.txt` with `TextReader` when the resource exists. Custom metadata `source` is `knowledge-base.txt`. Then `ingestDocuments`.
* On any exception, log a warning `Skipped initial knowledge load: …` and continue.
* `ingestText(content, sourceName)` builds one `Document` with metadata `source` = `sourceName`, then `ingestDocuments`.
* `ingestDocuments` uses `TokenTextSplitter.builder().withChunkSize(400).withMinChunkSizeChars(100).withKeepSeparator(true)`. It calls `vectorStore.add` and returns the chunk count.

Seed file body, four lines:

```text
Project Overview: AgenticAI Enterprise Assistant
Architecture: Built with Spring Boot 4.1, Spring AI 2.0.1, Redis Stack Vector Database, and React 19.
Support Policy: Enterprise SLA guarantees 99.95% uptime with 15-minute response times for Severity-1 incidents.
Deployment Model: Uses cloud-native Redis Vector Search without requiring local Docker containers on Windows workstations.
```

## 6. HTTP controller

`ChatController` is `@RestController` `@RequestMapping("/api")`. It takes `ChatClient` and `IngestionService`.

Records:

* `ChatRequest(String message)`
* `ChatResponse(String reply, String timestamp)`
* `IngestRequest(String title, String content)`

`POST /chat`: blank message → `400` empty. Otherwise `200` with `reply` and `Instant.now().toString()`.

`POST /documents/ingest`: blank content → `400` body `{"error":"Content is required"}`. Otherwise source is the title, or `user-note-` plus `Instant.now().toEpochMilli()` when the title is blank. Response map keys are `status` (`indexed`), `source`, and `chunks`.

## 7. CORS

`CorsConfig` implements `WebMvcConfigurer`. Mapping `/api/**`, origin `http://localhost:5173`, methods `GET`, `POST`, `OPTIONS`, headers `*`.

## 8. What this design does not include

No conversation id, no message window, no tools, no streaming body, no binary frames, no second socket, no local Redis process.
