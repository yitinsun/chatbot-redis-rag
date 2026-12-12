# chatbot-redis-rag

A single-user RAG chatbot. You type a question. The Spring Boot service embeds it, retrieves the closest notes from a Redis Cloud vector index, and returns one complete reply. The React page can also store a new note in that index.

There is no account, no voice, and no memory of earlier questions. Behavior is specified under `specs/`. This file is only how to run it.

| | |
| --- | --- |
| Page | http://localhost:5173 |
| API | http://localhost:8080 |
| Ask | `POST /api/chat` |
| Store a note | `POST /api/documents/ingest` |
| Contract | `specs/contracts/http.md` |
| Page manual | `.assets/Chatbot-Guidelines.md` |

The backend and the page are in the tree. `mvn clean test` has been run; the recorded result is in `specs/scenarios/01-greenfield.md`. Image `chatbot-redis-rag:1.0.0` was built on 2026-12-12. The container has not been started. Port 8080 is the `mvn spring-boot:run` process.

## Prerequisites

| Tool | Version |
| --- | --- |
| JDK | 21 |
| Maven | 3.9+ |
| Node.js | 24 (page only; not a backend dependency) |
| OpenAI | A key whose organization can call `gpt-4o-mini` and `text-embedding-3-small` |
| Redis | The Redis Cloud database in `specs/greenfield/TECH_STACK.md` (RediSearch, TLS off) |

## Configuration

The process reads configuration from the environment. It does not load a `.env` file. Do not commit a key or a password. Placeholders below are not real secrets.

| Variable | Required | Default |
| --- | --- | --- |
| `OPENAI_API_KEY` | yes | none |
| `REDIS_PASSWORD` | yes | none |
| `REDIS_USERNAME` | no | `default` |
| `REDIS_HOST` | no | the host in `TECH_STACK.md` |
| `REDIS_PORT` | no | `11238` |

`application.yml` maps the two required variables with `${OPENAI_API_KEY}` and `${REDIS_PASSWORD}` and no defaults. Do not put the values in YAML, Java, the audit log, metrics, scenario Outputs, or this file.

### Windows PowerShell

Set them for your Windows user, using your own values in place of the placeholders:

```powershell
[Environment]::SetEnvironmentVariable('OPENAI_API_KEY', 'your-key-here', 'User')
[Environment]::SetEnvironmentVariable('REDIS_PASSWORD', 'your-redis-password', 'User')
[Environment]::SetEnvironmentVariable('REDIS_USERNAME', 'default', 'User')
```

Quit Cursor and open it again. A terminal opened by an editor that is already running keeps the old environment. Reload that shell without printing the values:

```powershell
$env:OPENAI_API_KEY = [Environment]::GetEnvironmentVariable('OPENAI_API_KEY', 'User')
$env:REDIS_PASSWORD = [Environment]::GetEnvironmentVariable('REDIS_PASSWORD', 'User')
$env:REDIS_USERNAME = 'default'
if ([string]::IsNullOrWhiteSpace($env:OPENAI_API_KEY)) { 'OPENAI_API_KEY unset' } else { 'OPENAI_API_KEY set' }
if ([string]::IsNullOrWhiteSpace($env:REDIS_PASSWORD)) { 'REDIS_PASSWORD unset' } else { 'REDIS_PASSWORD set' }
```

Stop a backend that is already running, then start it again. A running process does not see variables you set afterwards.

For one window only, assign the placeholders above to `$env:OPENAI_API_KEY` and `$env:REDIS_PASSWORD` in that window. Do not save that assignment in the repo.

### macOS and Linux

```bash
export OPENAI_API_KEY='your-key-here'
export REDIS_PASSWORD='your-redis-password'
export REDIS_USERNAME='default'
```

Restart the backend after exporting. Add the exports to your shell profile only if later terminals should see them.

## Run

1. Start the API from the repo root or from `backend/`:

   ```powershell
   mvn spring-boot:run
   ```

   Wait for `Started ChatbotApplication`. A successful seed load logs `Loaded initial knowledge base into Redis Vector Store.`

2. Start the page from `frontend/`:

   ```powershell
   npm install
   npm run dev
   ```

3. Open http://localhost:5173. The CORS allow-list is that origin. `http://127.0.0.1:5173` is a different origin and the browser will block the API calls.

Stop each process with Ctrl+C. That does not stop Redis Cloud.

### Compose

Set the variables in the shell first. Compose passes them through and does not start Redis. Image `chatbot-redis-rag:1.0.0` is already built. `docker compose up` would also publish port 8080, so stop the Maven process first.

```powershell
docker compose up --build
```

## Tests

From `backend/`:

```powershell
mvn clean test
```

The suite uses doubles. It does not call OpenAI or Redis Cloud, and it does not need the two secrets. Copy any coverage ratio from `backend/target/site/jacoco/jacoco.csv` after that command. Do not estimate it.

The page has no coverage gate. The manual checks are `specs/frontend/TESTING_PLAN.md`.

## Troubleshooting

| What you see | What to do |
| --- | --- |
| `No plugin found for prefix 'spring-boot'` | Run Maven from the repo root or from `backend/`. |
| `WRONGPASS` | This shell's `REDIS_PASSWORD` does not match Redis. Reload it from the user environment. Do not add a YAML default. |
| `JedisConnectionFactory` was not found | Keep `spring.data.redis.client-type: jedis` in `application.yml`. |
| OpenAI HTTP 429, no credits | Index creation calls the embeddings API once. Add credits, then start again. |
| Port 8080 already in use | Stop the backend that is already listening. |
| The page cannot reach `http://localhost:8080` | Start the backend, then send again. Use `http://localhost:5173`, not `127.0.0.1`. |

Page layout and the exact on-screen sentences are in `.assets/Chatbot-Guidelines.md`.

## Further reading

| If you want | Read |
| --- | --- |
| Why the API is shaped this way | `specs/greenfield/PRD.md` and `specs/contracts/http.md` |
| What may be installed | `specs/greenfield/TECH_STACK.md` and `specs/frontend/TECH_STACK.md` |
| What the agent must not change | `AGENTS.md` |
| How the spec set was built | `.assets/SDD-Summary-Report.md` |
