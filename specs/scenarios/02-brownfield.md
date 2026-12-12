# Brownfield scenario

**Intent:** record signed changes after Gate 4. This file is an evaluation index. It does not generate code. The file map is `.assets/SDD-Structure.txt`.

## Playbooks

`[APPROVED: yitin]` on `specs/scenarios/*.md` refines this index. It does not sign a product change.

`specs/brownfield/recap.md` is the documentation playbook requested in chat after Gate 4. It writes `.assets/SDD-Summary-Report.md` and `.assets/Chatbot-Guidelines.md`. It does not change Java, routes, or dependencies. `spring.data.redis.client-type: jedis`, the root aggregator `pom.xml`, and `frontend/` stay on the greenfield index or under `specs/frontend/`. They are not extra playbooks.

A further playbook needs a new human signature and a new section here that names the file.

**Outputs present in the workspace:**

- `.assets/SDD-Summary-Report.md`
- `.assets/Chatbot-Guidelines.md`
- No new `mvn clean test`. The Gate 4 ratio in `01-greenfield.md` is unchanged. The image build is recorded there. This playbook did not build it.
