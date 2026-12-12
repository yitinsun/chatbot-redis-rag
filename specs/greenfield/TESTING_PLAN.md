# Automated test verification suite plan

Gate 4 runs from `backend/`: `mvn clean test` on JDK 21. JaCoCo line coverage must be **≥ 80%**. No `@Disabled` and no `@Ignore`. The file map is `.assets/SDD-Structure.txt`.

Doubles replace `ChatClient` and `VectorStore`. The suite must not call OpenAI and must not connect to Redis Cloud. It must not need `OPENAI_API_KEY` or `REDIS_PASSWORD`.

## 1. Unit testing matrix

### 1.1 `service/IngestionServiceTest.java`

| Case | Expect |
| --- | --- |
| Classpath seed exists | `vectorStore.add` is called and the documents carry `source` = `knowledge-base.txt` |
| Seed resource missing | startup returns without calling `add` |
| Seed read throws | warning path; the bean still starts; `add` is not required |
| `ingestText("hello", "Q4")` | splitter output is added; the returned count equals the chunk list size; metadata `source` is `Q4` |

Use a `VectorStore` double. Do not construct a real `RedisVectorStore`.

## 2. HTTP (`controller/ChatControllerTest.java`)

Stand the controller up with a `ChatClient` double and an `IngestionService` double. Do not boot Redis.

| Case | Expect |
| --- | --- |
| `POST /api/chat` with a blank `message` | **400**, empty body, chat model not called |
| `POST /api/chat` with `{"message":"What is the SLA?"}` | **200**, body has `reply` from the double and a `timestamp` string |
| `POST /api/documents/ingest` with blank `content` | **400**, `{"error":"Content is required"}`, ingest not called |
| `POST /api/documents/ingest` with title `Notes` and content | **200**, `status` = `indexed`, `source` = `Notes`, `chunks` from the double |
| Ingest with blank title | `source` starts with `user-note-` |

CORS is configuration, not a reason to call the network. A MockMvc check may assert the allowed origin `http://localhost:5173` on `/api/**` if that stays inside the same test JVM.

## 3. Automated agent workflow cycle

1. Run `mvn clean test` in `backend/`.
2. On failure, repair production or test code. Do not weaken an assertion in this plan and do not lower the 0.80 rule.
3. Append `SDLC_AUDIT_LOG.json`. Copy `jacoco_line_ratio` from `backend/target/site/jacoco/jacoco.csv` only after a real run. Until then the metrics field stays null.
