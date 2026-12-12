# Frontend technology stack

This is the only allowed toolchain for `frontend/`. It is not part of `backend/pom.xml`. The file map is `.assets/SDD-Structure.txt`.

## 1. Versions

* **Runtime:** Node.js **24**
* **UI:** React 19, TypeScript 5
* **Build:** Vite (`npm create vite@latest frontend -- --template react-ts`)
* **CSS:** Tailwind CSS 4, wired with `@tailwindcss/vite` and `@import "tailwindcss"`

Module root: `frontend/` (`frontend/package.json`).

## 2. Dependency allow-list

Runtime and build, beyond the Vite React-TypeScript template:

* `lucide-react`
* `tailwindcss`
* `@tailwindcss/vite`

Do not add a component library, a markdown package, a chat SDK, socket.io, or an HTTP client other than `fetch`. v1 has no required test runner and no coverage percentage.

## 3. Source files

| File | Role |
| --- | --- |
| `frontend/src/App.tsx` | The one page in `DESIGN.md` |
| `frontend/src/main.tsx` | Vite entry. Renders `App` |
| `frontend/src/index.css` | Tailwind import and `.animate-fadeIn` |
| `frontend/vite.config.ts` | React plugin and the Tailwind plugin. No proxy |
| `frontend/index.html` | Vite shell |

`API_BASE` is `http://localhost:8080/api`. The backend CORS filter is what allows the browser on port 5173. Do not replace that with a Vite proxy.

## 4. Dev server

`npm run dev` from `frontend/`. The page is `http://localhost:5173`.
