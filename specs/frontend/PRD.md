# Frontend PRD: RAG chatbot page

The page is one React view. It asks the backend and it can feed a note into Redis. It does not add routes. The wire is `specs/contracts/http.md`. The file map is `.assets/SDD-Structure.txt`. Build this only after backend Gate 4.

## 1. What the user can do

* Read a welcome line from the assistant.
* Type a question and send it.
* See their line, then the assistant `reply`.
* Open **Feed Redis Knowledge**, paste a title and a note, and store it.
* See how many chunks were stored, or an error line if the call failed.

## 2. Screens

### 2.1 Transcript

* First message, role assistant: `Hello! I am your Spring AI + Redis Vector RAG Assistant. Ask me anything about your indexed knowledge base, or add new knowledge using the "Feed Redis" button above.`
* Each later message shows the text and a short local time.
* User lines align to the right. Assistant lines align to the left.
* While a chat request is in flight, show `Retrieving vector context from Redis & generating response...`.
* If `fetch` fails, the assistant line is: `Unable to reach the Spring AI backend at `http://localhost:8080`. Please ensure Spring Boot and Redis are running.`

### 2.2 Composer

* Placeholder: `Ask a question grounded in your Redis Vector knowledge base...`
* Send is disabled when the input is blank or a request is in flight.
* Submit posts `{ "message" }` to `http://localhost:8080/api/chat`.
* A non-OK response uses the same failure line as a network error.

### 2.3 Knowledge drawer

* Header control label: `Feed Redis Knowledge`.
* Drawer title: `Add Real-Time Data to Redis Vector Store`.
* Title placeholder: `Document title (e.g., Q4 Release Notes)`.
* Body placeholder: `Paste facts, policies, or updates here to embed into Redis...`
* Submit label: `Store in Redis`. While the request runs: `Embedding...`.
* Submit posts `{ "title", "content" }` to `http://localhost:8080/api/documents/ingest`.
* Success text: `Indexed <chunks> vector chunk(s) into Redis under "<source>".`
* Failure text: `Error indexing document into Redis Vector Store.`
* A failure must not use the success color or the success icon.

## 3. State shown to the user

The header title is `Spring AI RAG Assistant` with the badge `Redis Vector Connected` and the line `Retrieval-Augmented Generation • Spring Boot + Redis Stack`. There is no login, no voice control, and no conversation-id field.
