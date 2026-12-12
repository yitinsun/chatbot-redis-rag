# Frontend test plan

There is no coverage percentage and no required test runner. These checks are manual, in a browser, after backend Gate 4. The file map is `.assets/SDD-Structure.txt`. The wire is `specs/contracts/http.md`.

## 1. Ask

| Step | Expect |
| --- | --- |
| Open `http://localhost:5173` | Welcome line from `PRD.md` is visible |
| Send a blank composer | The button does not submit |
| Send a question while the backend is up | A user bubble, then an assistant bubble whose text is `reply` |
| Stop the backend and send | The assistant line names `http://localhost:8080` |

## 2. Feed

| Step | Expect |
| --- | --- |
| Open **Feed Redis Knowledge** | Title, body, and **Store in Redis** |
| Submit an empty body | The button does not submit |
| Submit a title and a note while the backend is up | Emerald line `Indexed <n> vector chunk(s) into Redis under "<source>".` |
| Submit while the backend is down | Rose line `Error indexing document into Redis Vector Store.` and an X icon, not a check |

Do not add a frame type, a new path, or a second page to make a check pass.
