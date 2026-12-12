# RAG Chatbot with Spring AI and Redis Vector Store

Here is a complete, production-ready architecture and full-stack implementation for your RAG Chatbot using **Spring AI (2.x)**, **Redis Vector Store (without Docker)**, and **React**, structured specifically for your workspace path (`C:\dev\ws\github\agenticAI\chatbot-redis-rag\1\chatbot-redis-rag`).

---

## 1. Architecture & Project Structure

To run Redis Vector Search on Windows **without Docker**, the cleanest approach is **Redis Cloud (Free Tier)**—because standard Windows Redis ports (like Memurai or bare Redis OSS binaries) lack the **RediSearch** vector indexing module required by Spring AI's `RedisVectorStore`.

```text
C:\dev\ws\github\agenticAI\chatbot-redis-rag\1\chatbot-redis-rag\
├── backend\                                  # Spring Boot 4.1 & Spring AI 2.0.x
│   ├── pom.xml
│   └── src\main\
│       ├── java\com\agenticai\chatbot\
│       │   ├── ChatbotApplication.java       # Spring Boot entry point
│       │   ├── config\
│       │   │   ├── RagConfig.java            # ChatClient + QuestionAnswerAdvisor wiring
│       │   │   └── CorsConfig.java           # React frontend CORS access
│       │   ├── controller\
│       │   │   └── ChatController.java       # /api/chat & /api/documents/ingest
│       │   └── service\
│       │       └── IngestionService.java     # ETL pipeline -> RedisVectorStore
│       └── resources\
│           ├── application.yml
│           └── docs\
│               └── knowledge-base.txt        # Sample domain knowledge to index
└── frontend\                                 # React 19 + TypeScript + Vite + Tailwind
    ├── package.json
    ├── index.html
    └── src\
        ├── App.tsx                           # Modern Chatbot UI with scenic artwork
        └── main.tsx

```

---

## 2. Step 1: Set Up Redis Vector DB (No Docker)

1. Go to [Redis Cloud](https://redis.io/try-free/) and create a free account.
2. Create a **Fixed Plan -> Free Tier (30MB)** subscription.
3. Create a database and ensure the **Database Type** is set to **Redis Stack** (this enables `FT.CREATE` and `FT.SEARCH` vector capabilities).
4. Copy your **Public Endpoint** and **Default User Password**.

This project uses the Redis Cloud database below.

| Field | Value |
| --- | --- |
| Host | `stelliform-impartial-belief-26397.db.redis.io` |
| Port | `11238` |
| Username | `default` |
| Password | environment variable `REDIS_PASSWORD` only. Do not write the value in this file. |
| Public endpoint | `redis://default:<REDIS_PASSWORD>@stelliform-impartial-belief-26397.db.redis.io:11238` |

`--askpass` reads the password from the terminal. It does not put the value in the command line or in shell history.

```powershell
redis-cli -h stelliform-impartial-belief-26397.db.redis.io -p 11238 --user default --askpass
```
---

## 3. Step 2: Spring Boot + Spring AI Backend (`backend/`)

### `backend/pom.xml`

Spring AI 2.0.1 runs on Spring Boot 4.1 and uses the `spring-ai-starter-vector-store-redis` and `spring-ai-vector-store-advisor` artifacts.

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>4.1.1</version>
        <relativePath/>
    </parent>

    <groupId>com.agenticai</groupId>
    <artifactId>chatbot-backend</artifactId>
    <version>1.0.0</version>

    <properties>
        <java.version>21</java.version>
        <spring-ai.version>2.0.1</spring-ai.version>
    </properties>

    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>org.springframework.ai</groupId>
                <artifactId>spring-ai-bom</artifactId>
                <version>${spring-ai.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
        </dependencies>
    </dependencyManagement>

    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-webmvc</artifactId>
        </dependency>

        <!-- OpenAI Chat & Embedding Models -->
        <dependency>
            <groupId>org.springframework.ai</groupId>
            <artifactId>spring-ai-starter-model-openai</artifactId>
        </dependency>

        <!-- Redis Vector Store (Jedis + RediSearch) -->
        <dependency>
            <groupId>org.springframework.ai</groupId>
            <artifactId>spring-ai-starter-vector-store-redis</artifactId>
        </dependency>

        <!-- RAG QuestionAnswerAdvisor -->
        <dependency>
            <groupId>org.springframework.ai</groupId>
            <artifactId>spring-ai-vector-store-advisor</artifactId>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>

```

### `backend/src/main/resources/application.yml`

Note: In Spring AI 2.x, `initialize-schema: true` is mandatory so Spring AI creates the RediSearch vector index automatically on startup.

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
      username: default
      password: ${REDIS_PASSWORD}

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

### `backend/src/main/java/com/agenticai/chatbot/ChatbotApplication.java`

```java
package com.agenticai.chatbot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ChatbotApplication {

    public static void main(String[] args) {
        SpringApplication.run(ChatbotApplication.class, args);
    }
}

```

### `backend/src/main/java/com/agenticai/chatbot/config/RagConfig.java`

Configures the `ChatClient` with `QuestionAnswerAdvisor`. Whenever a user asks a question, Spring AI embeds the query, retrieves the top matching chunks from Redis, and augments the prompt automatically.

```java
package com.agenticai.chatbot.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RagConfig {

    private static final String SYSTEM_PROMPT = """
            You are an intelligent, helpful AI assistant backed by a live knowledge base.
            Answer the user's question accurately using the retrieved context provided.
            If the answer is not present in the retrieved context, clearly state what you know
            and avoid fabricating facts. Keep responses clear, well-structured, and natural.
            """;

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder, VectorStore vectorStore) {
        QuestionAnswerAdvisor ragAdvisor = QuestionAnswerAdvisor.builder(vectorStore)
                .searchRequest(SearchRequest.builder()
                        .topK(4)
                        .similarityThreshold(0.55)
                        .build())
                .build();

        return builder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultAdvisors(ragAdvisor)
                .build();
    }
}

```

### `backend/src/main/java/com/agenticai/chatbot/config/CorsConfig.java`

```java
package com.agenticai.chatbot.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins("http://localhost:5173")
                .allowedMethods("GET", "POST", "OPTIONS")
                .allowedHeaders("*");
    }
}

```

### `backend/src/main/java/com/agenticai/chatbot/service/IngestionService.java`

Handles loading documents into Redis Vector Store at startup and via API uploads.

```java
package com.agenticai.chatbot.service;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class IngestionService {

    private static final Logger log = LoggerFactory.getLogger(IngestionService.class);
    private final VectorStore vectorStore;

    @Value("classpath:docs/knowledge-base.txt")
    private Resource defaultKnowledgeResource;

    public IngestionService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @PostConstruct
    public void loadInitialKnowledge() {
        try {
            if (defaultKnowledgeResource.exists()) {
                TextReader reader = new TextReader(defaultKnowledgeResource);
                reader.getCustomMetadata().put("source", "knowledge-base.txt");
                List<Document> rawDocs = reader.get();
                ingestDocuments(rawDocs);
                log.info("Loaded initial knowledge base into Redis Vector Store.");
            }
        } catch (Exception e) {
            log.warn("Skipped initial knowledge load: {}", e.getMessage());
        }
    }

    public int ingestText(String content, String sourceName) {
        Document doc = new Document(content, Map.of("source", sourceName));
        return ingestDocuments(List.of(doc));
    }

    private int ingestDocuments(List<Document> documents) {
        TokenTextSplitter splitter = TokenTextSplitter.builder()
                .withChunkSize(400)
                .withMinChunkSizeChars(100)
                .withKeepSeparator(true)
                .build();

        List<Document> chunks = splitter.apply(documents);
        vectorStore.add(chunks);
        return chunks.size();
    }
}

```

### `backend/src/main/java/com/agenticai/chatbot/controller/ChatController.java`

Exposes both `/api/chat` (for querying the RAG pipeline) and `/api/documents/ingest` (so users can feed new live data into Redis right from the UI).

```java
package com.agenticai.chatbot.controller;

import com.agenticai.chatbot.service.IngestionService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ChatController {

    private final ChatClient chatClient;
    private final IngestionService ingestionService;

    public ChatController(ChatClient chatClient, IngestionService ingestionService) {
        this.chatClient = chatClient;
        this.ingestionService = ingestionService;
    }

    public record ChatRequest(String message) {}
    public record ChatResponse(String reply, String timestamp) {}
    public record IngestRequest(String title, String content) {}

    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(@RequestBody ChatRequest request) {
        if (request.message() == null || request.message().isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        String aiResponse = chatClient.prompt()
                .user(request.message())
                .call()
                .content();

        return ResponseEntity.ok(new ChatResponse(aiResponse, Instant.now().toString()));
    }

    @PostMapping("/documents/ingest")
    public ResponseEntity<Map<String, Object>> ingest(@RequestBody IngestRequest request) {
        if (request.content() == null || request.content().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Content is required"));
        }

        String source = (request.title() == null || request.title().isBlank())
                ? "user-note-" + Instant.now().toEpochMilli()
                : request.title();

        int chunksStored = ingestionService.ingestText(request.content(), source);
        return ResponseEntity.ok(Map.of(
                "status", "indexed",
                "source", source,
                "chunks", chunksStored
        ));
    }
}

```

### `backend/src/main/resources/docs/knowledge-base.txt`

```text
Project Overview: AgenticAI Enterprise Assistant
Architecture: Built with Spring Boot 4.1, Spring AI 2.0.1, Redis Stack Vector Database, and React 19.
Support Policy: Enterprise SLA guarantees 99.95% uptime with 15-minute response times for Severity-1 incidents.
Deployment Model: Uses cloud-native Redis Vector Search without requiring local Docker containers on Windows workstations.

```

---

## 4. Step 3: React Frontend GUI (`frontend/`)

Initialize the React app in `frontend/` using Vite + Tailwind CSS + Lucide icons:

```powershell
cd C:\dev\ws\github\agenticAI\chatbot-redis-rag\1\chatbot-redis-rag
npm create vite@latest frontend -- --template react-ts
cd frontend
npm install lucide-react tailwindcss @tailwindcss/vite

```

### `frontend/vite.config.ts`

```ts
import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';

export default defineConfig({
  plugins: [react(), tailwindcss()],
});

```

### `frontend/src/index.css`

```css
@import "tailwindcss";

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(-4px); }
  to { opacity: 1; transform: none; }
}

.animate-fadeIn {
  animation: fadeIn 0.2s ease-out;
}

```

### `frontend/src/App.tsx`

This implements a glassmorphic conversational chatbot interface layered over a curated high-resolution scenic background image, complete with a **Knowledge Base Drawer** so you can add fresh facts into Redis in real time and test RAG retrieval immediately.

```tsx
import React, { useState, useRef, useEffect } from 'react';
import {
  Send,
  Bot,
  User,
  Database,
  Sparkles,
  PlusCircle,
  CheckCircle2,
  Loader2,
  X,
} from 'lucide-react';

interface Message {
  id: string;
  role: 'user' | 'assistant';
  content: string;
  timestamp: string;
}

const API_BASE = 'http://localhost:8080/api';

// High-resolution scenic backdrop image
const HERO_IMAGE_URL =
  'https://images.unsplash.com/photo-1451187580459-43490279c0fa?auto=format&fit=crop&w=2072&q=80';

export default function App() {
  const [messages, setMessages] = useState<Message[]>([
    {
      id: 'welcome',
      role: 'assistant',
      content:
        'Hello! I am your Spring AI + Redis Vector RAG Assistant. Ask me anything about your indexed knowledge base, or add new knowledge using the "Feed Redis" button above.',
      timestamp: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
    },
  ]);
  const [input, setInput] = useState('');
  const [isLoading, setIsLoading] = useState(false);

  // Knowledge ingestion modal state
  const [showIngest, setShowIngest] = useState(false);
  const [docTitle, setDocTitle] = useState('');
  const [docContent, setDocContent] = useState('');
  const [ingestStatus, setIngestStatus] = useState<string | null>(null);
  const [isIngesting, setIsIngesting] = useState(false);

  const bottomRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, isLoading]);

  const sendMessage = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!input.trim() || isLoading) return;

    const userMsg: Message = {
      id: crypto.randomUUID(),
      role: 'user',
      content: input.trim(),
      timestamp: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
    };

    setMessages((prev) => [...prev, userMsg]);
    setInput('');
    setIsLoading(true);

    try {
      const res = await fetch(`${API_BASE}/chat`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ message: userMsg.content }),
      });

      if (!res.ok) throw new Error('Failed to fetch AI response');
      const data = await res.json();

      setMessages((prev) => [
        ...prev,
        {
          id: crypto.randomUUID(),
          role: 'assistant',
          content: data.reply,
          timestamp: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
        },
      ]);
    } catch {
      setMessages((prev) => [
        ...prev,
        {
          id: crypto.randomUUID(),
          role: 'assistant',
          content:
            'Unable to reach the Spring AI backend at `http://localhost:8080`. Please ensure Spring Boot and Redis are running.',
          timestamp: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
        },
      ]);
    } finally {
      setIsLoading(false);
    }
  };

  const handleIngest = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!docContent.trim() || isIngesting) return;

    setIsIngesting(true);
    setIngestStatus(null);

    try {
      const res = await fetch(`${API_BASE}/documents/ingest`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ title: docTitle, content: docContent }),
      });

      if (!res.ok) throw new Error('Ingestion failed');
      const data = await res.json();
      setIngestStatus(`Indexed ${data.chunks} vector chunk(s) into Redis under "${data.source}".`);
      setDocTitle('');
      setDocContent('');
    } catch {
      setIngestStatus('Error indexing document into Redis Vector Store.');
    } finally {
      setIsIngesting(false);
    }
  };

  return (
    <div
      className="min-h-screen w-full bg-cover bg-center bg-fixed flex items-center justify-center p-4 md:p-8 relative"
      style={{ backgroundImage: `url(${HERO_IMAGE_URL})` }}
    >
      {/* Ambient dark gradient overlay */}
      <div className="absolute inset-0 bg-slate-950/70 backdrop-blur-[2px]" />

      {/* Main Glassmorphic Chat Container */}
      <div className="relative z-10 w-full max-w-4xl h-[88vh] flex flex-col rounded-3xl overflow-hidden border border-white/15 bg-slate-900/75 backdrop-blur-xl shadow-2xl">
        {/* Header with Visual Banner Accent */}
        <header className="relative px-6 py-4 border-b border-white/10 flex items-center justify-between bg-gradient-to-r from-indigo-950/90 via-slate-900/90 to-cyan-950/90">
          <div className="flex items-center gap-3.5">
            <div className="h-11 w-11 rounded-2xl bg-gradient-to-br from-cyan-400 to-indigo-600 flex items-center justify-center shadow-lg shadow-cyan-500/20">
              <Sparkles className="w-6 h-6 text-white" />
            </div>
            <div>
              <h1 className="text-lg font-semibold text-white tracking-tight flex items-center gap-2">
                Spring AI RAG Assistant
                <span className="text-[11px] font-medium px-2 py-0.5 rounded-full bg-emerald-500/20 text-emerald-300 border border-emerald-400/30">
                  Redis Vector Connected
                </span>
              </h1>
              <p className="text-xs text-slate-300">
                Retrieval-Augmented Generation • Spring Boot + Redis Stack
              </p>
            </div>
          </div>

          <button
            onClick={() => {
              setShowIngest(!showIngest);
              setIngestStatus(null);
            }}
            className="flex items-center gap-2 px-3.5 py-2 rounded-xl text-xs font-medium bg-white/10 hover:bg-white/20 text-white border border-white/15 transition cursor-pointer"
          >
            <Database className="w-4 h-4 text-cyan-300" />
            Feed Redis Knowledge
          </button>
        </header>

        {/* Collapsible Redis Knowledge Ingestion Drawer */}
        {showIngest && (
          <div className="p-5 bg-slate-950/90 border-b border-cyan-500/30 animate-fadeIn">
            <div className="flex items-center justify-between mb-3">
              <h2 className="text-sm font-semibold text-cyan-300 flex items-center gap-2">
                <PlusCircle className="w-4 h-4" />
                Add Real-Time Data to Redis Vector Store
              </h2>
              <button
                onClick={() => setShowIngest(false)}
                className="text-slate-400 hover:text-white cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            </div>
            <form onSubmit={handleIngest} className="space-y-3">
              <input
                type="text"
                placeholder="Document title (e.g., Q4 Release Notes)"
                value={docTitle}
                onChange={(e) => setDocTitle(e.target.value)}
                className="w-full px-3.5 py-2 rounded-xl bg-slate-900 border border-white/15 text-sm text-white placeholder-slate-400 focus:outline-none focus:border-cyan-400"
              />
              <textarea
                rows={3}
                placeholder="Paste facts, policies, or updates here to embed into Redis..."
                value={docContent}
                onChange={(e) => setDocContent(e.target.value)}
                className="w-full px-3.5 py-2 rounded-xl bg-slate-900 border border-white/15 text-sm text-white placeholder-slate-400 focus:outline-none focus:border-cyan-400"
              />
              <div className="flex items-center justify-between">
                {ingestStatus ? (
                  <span className={`text-xs flex items-center gap-1.5 ${ingestStatus.startsWith('Error') ? 'text-rose-300' : 'text-emerald-300'}`}>
                    {ingestStatus.startsWith('Error') ? <X className="w-4 h-4" /> : <CheckCircle2 className="w-4 h-4" />}
                    {ingestStatus}
                  </span>
                ) : (
                  <span className="text-xs text-slate-400">
                    Chunks are embedded automatically via Spring AI EmbeddingModel.
                  </span>
                )}
                <button
                  type="submit"
                  disabled={isIngesting || !docContent.trim()}
                  className="px-4 py-2 rounded-xl text-xs font-semibold bg-cyan-500 hover:bg-cyan-400 disabled:opacity-50 text-slate-950 transition cursor-pointer"
                >
                  {isIngesting ? 'Embedding...' : 'Store in Redis'}
                </button>
              </div>
            </form>
          </div>
        )}

        {/* Chat Message Stream */}
        <main className="flex-1 overflow-y-auto p-6 space-y-5">
          {messages.map((msg) => {
            const isUser = msg.role === 'user';
            return (
              <div
                key={msg.id}
                className={`flex items-start gap-3.5 ${isUser ? 'flex-row-reverse' : ''}`}
              >
                <div
                  className={`h-9 w-9 rounded-xl flex items-center justify-center shrink-0 ${
                    isUser
                      ? 'bg-indigo-600 text-white'
                      : 'bg-slate-800 border border-cyan-500/30 text-cyan-300'
                  }`}
                >
                  {isUser ? <User className="w-5 h-5" /> : <Bot className="w-5 h-5" />}
                </div>

                <div
                  className={`max-w-[78%] rounded-2xl px-4 py-3 text-sm leading-relaxed shadow-md ${
                    isUser
                      ? 'bg-gradient-to-br from-indigo-600 to-blue-600 text-white rounded-tr-sm'
                      : 'bg-slate-800/90 text-slate-100 border border-white/10 rounded-tl-sm'
                  }`}
                >
                  <p className="whitespace-pre-wrap">{msg.content}</p>
                  <span
                    className={`block text-[10px] mt-1.5 ${
                      isUser ? 'text-indigo-200 text-right' : 'text-slate-400'
                    }`}
                  >
                    {msg.timestamp}
                  </span>
                </div>
              </div>
            );
          })}

          {isLoading && (
            <div className="flex items-center gap-3 text-cyan-300 text-xs">
              <div className="h-9 w-9 rounded-xl bg-slate-800 border border-cyan-500/30 flex items-center justify-center">
                <Loader2 className="w-4 h-4 animate-spin" />
              </div>
              <span className="bg-slate-800/80 border border-white/10 px-4 py-2.5 rounded-2xl text-slate-300">
                Retrieving vector context from Redis & generating response...
              </span>
            </div>
          )}
          <div ref={bottomRef} />
        </main>

        {/* Conversational Input Box */}
        <form
          onSubmit={sendMessage}
          className="p-4 bg-slate-950/80 border-t border-white/10 flex items-center gap-3"
        >
          <input
            type="text"
            value={input}
            onChange={(e) => setInput(e.target.value)}
            placeholder="Ask a question grounded in your Redis Vector knowledge base..."
            className="flex-1 bg-slate-900/90 text-white placeholder-slate-400 text-sm px-4 py-3.5 rounded-2xl border border-white/15 focus:outline-none focus:border-cyan-400 transition"
          />
          <button
            type="submit"
            disabled={isLoading || !input.trim()}
            className="h-12 px-5 rounded-2xl bg-gradient-to-r from-cyan-500 to-indigo-600 hover:from-cyan-400 hover:to-indigo-500 disabled:opacity-40 text-white font-medium text-sm flex items-center gap-2 shadow-lg shadow-indigo-500/25 transition cursor-pointer"
          >
            <span>Send</span>
            <Send className="w-4 h-4" />
          </button>
        </form>
      </div>
    </div>
  );
}

```

---

## 5. Running the Full Stack on Windows (PowerShell)

Open two PowerShell terminals in `C:\dev\ws\github\agenticAI\chatbot-redis-rag\1\chatbot-redis-rag`:

**Terminal 1 — Start Spring AI Backend:**

```powershell
cd C:\dev\ws\github\agenticAI\chatbot-redis-rag\1\chatbot-redis-rag\backend

# Set OPENAI_API_KEY and REDIS_PASSWORD in this shell first. See README.md.
# Do not paste either value into this file.

mvn spring-boot:run

```

**Terminal 2 — Start React Frontend:**

```powershell
cd C:\dev\ws\github\agenticAI\chatbot-redis-rag\1\chatbot-redis-rag\frontend
npm run dev

```

Open `http://localhost:5173`, click **Feed Redis Knowledge** to add custom information (or query the preloaded `knowledge-base.txt`), and ask questions in the chat window.