# Frontend design

One page. Words and requests are in `specs/frontend/PRD.md`. The file map is `.assets/SDD-Structure.txt`.

## 1. Layout

* Full viewport. Background image `https://images.unsplash.com/photo-1451187580459-43490279c0fa?auto=format&fit=crop&w=2072&q=80`, covered and fixed.
* A dark slate overlay (`bg-slate-950/70`) sits on the image.
* The panel is centered, max width `4xl`, height about `88vh`, rounded, glass (`bg-slate-900/75`, blur, light border).

## 2. Header

* Left: a cyan-to-indigo mark with a sparkle icon, the title, the emerald **Redis Vector Connected** badge, and the subtitle.
* Right: the **Feed Redis Knowledge** button. It toggles the drawer and clears the ingest status.

## 3. Drawer

* Shown under the header when open. Cyan heading, close icon, title field, three-row body, status line, submit button.
* Idle hint: `Chunks are embedded automatically via Spring AI EmbeddingModel.`
* Success status is emerald with a check icon.
* Error status is rose with an X icon. The error string starts with `Error`.

## 4. Transcript and composer

* Messages scroll. The view follows the latest line.
* User bubble: indigo-to-blue, user icon. Assistant bubble: slate, bot icon.
* The composer is a single text field and a **Send** button on a dark bar. The button uses a cyan-to-indigo gradient.

Do not add a second page, a sidebar of threads, or a microphone.
