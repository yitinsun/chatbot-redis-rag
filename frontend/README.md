# chatbot-redis-rag page

One React page for the RAG chatbot. It posts JSON to `http://localhost:8080/api`. It does not add routes, a proxy, or a second API.

## Prerequisites

Node.js 24. The backend must be running before Ask or Store will succeed. Keys and the backend command are in the root `README.md`.

## Scripts

From this directory:

| Command | What it does |
| --- | --- |
| `npm install` | Install the Vite template plus the allow-listed packages |
| `npm run dev` | Dev server at http://localhost:5173 |
| `npm run build` | Typecheck and production build |
| `npm run lint` | Oxlint, as provided by the Vite template |

Open http://localhost:5173. Do not open `http://127.0.0.1:5173`. CORS on the API allows the `localhost` origin only.

What you should see is `.assets/Chatbot-Guidelines.md`. The manual checks are `specs/frontend/TESTING_PLAN.md`. There is no frontend coverage percentage.

Do not add a component kit, a markdown package, socket.io, an HTTP client other than `fetch`, the React Compiler, or another lint plugin. The allow-list is `specs/frontend/TECH_STACK.md`.
