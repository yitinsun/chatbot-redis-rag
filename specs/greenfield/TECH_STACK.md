# Technology stack profile: Spring MVC RAG chatbot (Java 21, Redis Cloud, Spring AI)

This document is the **only** allowed backend toolchain for v1. Packages not listed here are high-impact (see `ORCHESTRATION_MANIFEST.md` §5.1). The file map is `.assets/SDD-Structure.txt`.

**Explicitly out of v1 (do not add):** WebFlux, STOMP, JPA, Spring Security, springdoc, actuator, a Redis chat-memory starter, Dockerized Redis, Memurai, TLS (`spring.data.redis.ssl.enabled`). JDBC is not used.

**Frontend:** Node.js 24 and React are specified in `specs/frontend/TECH_STACK.md`. They are not dependencies of `backend/pom.xml`.

## 1. Core tooling versions

* **Language runtime:** Java 21 LTS
* **Framework:** Spring Boot **4.1.1** (parent POM)
* **AI:** Spring AI **2.0.1** BOM
* **Build:** Apache Maven 3.9+
* **Module root:** `backend/` (`backend/pom.xml`)
* **HTTP stack:** servlet MVC (`spring-boot-starter-webmvc`). Not WebFlux.
* **Coverage:** JaCoCo Maven plugin **0.8.12**, **minimum 80% line coverage**. `mvn clean test` fails below that bar.

`.assets/chatbot-redis-rag.md` once named `spring-ai-advisors-vector-store` and Boot 3.4. On this BOM the advisor artifact is `spring-ai-vector-store-advisor` and the parent is Boot 4.1.1. Do not also import the 1.x advisor artifact or `spring-boot-starter-web`.

## 2. Application dependency suite (`backend/pom.xml`)

`groupId` `com.agenticai`. `artifactId` `chatbot-backend`. Import `spring-ai-bom` `2.0.1` in `dependencyManagement`. Use `spring-boot-starter-parent` `4.1.1`. Do not pin starter versions separately from those BOMs.

```xml
<properties>
    <java.version>21</java.version>
    <spring-ai.version>2.0.1</spring-ai.version>
    <jacoco.version>0.8.12</jacoco.version>
</properties>
```

Dependencies:

* `spring-boot-starter-webmvc`
* `spring-ai-starter-model-openai` (`org.springframework.ai`)
* `spring-ai-starter-vector-store-redis` (`org.springframework.ai`)
* `spring-ai-vector-store-advisor` (`org.springframework.ai`)
* `spring-boot-starter-test` (test scope)

The design note's `pom.xml` omits the test starter and JaCoCo. v1 adds both. That is the Gate 4 bar, recorded in `specs/scenarios/03-ambiguous.md`.

Configure `jacoco-maven-plugin` so `mvn clean test` runs `prepare-agent` and a `check` rule: **LINE covered ratio ≥ 0.80**. Do not add other plugins without a high-impact signature.

## 3. Configuration (`backend/src/main/resources/application.yml`)

`OPENAI_API_KEY` and `REDIS_PASSWORD` have **no** defaults. Naming the variables is required. Writing either value, or a `redis://` URI that contains the password, into this spec, the audit log, or the metrics file is a violation. The design note currently embeds the password. Specs win: the running YAML must not.

`spring-ai-starter-vector-store-redis` builds `RedisVectorStore` from a `JedisConnectionFactory`. The same starter also brings Lettuce, and Boot selects Lettuce when `spring.data.redis.client-type` is unset. The running YAML sets `client-type: jedis` so that factory exists.

```yaml
server:
  port: 8080

spring:
  application:
    name: chatbot-redis-rag
  data:
    redis:
      host: ${REDIS_HOST:stelliform-impartial-belief-26397.db.redis.io}
      port: ${REDIS_PORT:11238}
      username: ${REDIS_USERNAME:default}
      password: ${REDIS_PASSWORD}
      client-type: jedis
  ai:
    openai:
      api-key: ${OPENAI_API_KEY}
      chat:
        options:
          model: gpt-4o-mini
          temperature: 0.3
      embedding:
        options:
          model: text-embedding-3-small
    vectorstore:
      redis:
        initialize-schema: true
        index-name: chatbot-rag-idx
        prefix: "doc:"
```

| Setting | v1 value |
| --- | --- |
| Chat model | `gpt-4o-mini`, temperature `0.3` |
| Embedding model | `text-embedding-3-small` |
| Redis host | `stelliform-impartial-belief-26397.db.redis.io` (`REDIS_HOST`) |
| Redis port | `11238` (`REDIS_PORT`) |
| Redis username | `default` (`REDIS_USERNAME`) |
| Redis password | environment only (`REDIS_PASSWORD`) |
| Redis client | `jedis` (`spring.data.redis.client-type`) |
| TLS | off |

Tests replace `ChatClient` and `VectorStore` with doubles. The test profile must not require `OPENAI_API_KEY` or `REDIS_PASSWORD`, and must not open a socket to OpenAI or to the Redis Cloud host.

## 4. Containers (Stage 6)

`backend/Dockerfile` runs the Boot jar on Java 21 and listens on **8080**. Root `docker-compose.yml` has the `chatbot` service only. It passes `OPENAI_API_KEY`, `REDIS_HOST`, `REDIS_PORT`, `REDIS_USERNAME`, and `REDIS_PASSWORD` through from the shell. It does not embed those values and it does not start Redis.
