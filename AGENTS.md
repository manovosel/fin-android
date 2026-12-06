# AGENTS.md

Project: fin-android (the FIN Android companion)
Memory/context for the pi coding agent in this directory. This file stores per-project notes that persist across sessions.

Startup requirement:
- Read this file before making changes in this directory/project.
- Keep project-specific notes here as needed.
- Do not store secrets or credentials here.

Rules that apply to this repo (taken from `~/source/fin/AGENTS.md`):
- FIN is the main application and stays in `~/source/fin`. This companion holds no budgeting, accounting or domain logic. Never change the `fin` repo from here: if the server contract is missing something, stop and report the evidence.
- The pairing contract this app speaks: the server console (`php api.php create-pairing [--label=NAME]`) prints a QR code of `fin://pair/?server=<address>&secret=<secret>`; the secret is one-time, valid for ten minutes, and is redeemed with `POST <server>/api.php` `{"action":"pairDevice","secret":"<secret>"}`, which answers once with `ok`, `device_id`, `label` and the capture credential (32 CSPRNG bytes as unpadded base64url). A wrong, used or expired secret is answered 401 `Pairing failed`; repeated wrong secrets are throttled with 429.
- The capture credential is not the API token, is not a WebAuthn device login, never opens a FIN session and authorizes exactly one action (`addPendingTransaction`). It is sent as `Authorization: Bearer <credential>`. A revoked device's credential stops working immediately.
- The credential must never be logged, printed or shown, and must never be included in a backup. It is stored encrypted with a Keystore-backed key.
- Pending transactions are inert device evidence on the server; the companion never turns one into an accounting record.
- **Generic / product-neutral naming is the default.** Application code, tests, fixtures, variables, documentation and generic UI copy use generic semantic names. Real provider/institution names are installation-owned data and never appear in this tree.
- **UI is mobile-first and compact.** Check every UI change at mobile width (about 390 px) before reporting.
- Tests must use synthetic fixtures; never test against real installation or production data. Do not generate synthetic scale data.
- The FIN backlog (`~/source/fin/docs/architecture/FIN_BACKLOG.md`) is the owner's; do not edit it from a task. Every Pi task report ends with a "Backlog impact" section.

<!-- pitask-check-iteration:start -->
Mandatory pre-work duplicate check:
- Before starting any work on a delivered Pi task, run `pitask-check-iteration` first, before any investigation, file reads, or verification.
- If it prints `ALREADY_REPORTED`, stop immediately. Do not investigate, do not verify, do not redo the work. Report to the user that this iteration was already completed and go idle.
- Only proceed with the task if it prints `OK`.
<!-- pitask-check-iteration:end -->

<!-- pitask-backlog:start -->
Backlog impact (every Pi task report):
- If the project has a backlog file, do not edit it while working on a task.
- Every Pi task report ends with a "Backlog impact" section listing, with exact current and proposed text: backlog items this task completes (propose removal), items whose text it changes or contradicts, and any inconsistency noticed while reading the backlog (stale task references, references to items that do not exist, wrong numbering, an out-of-date "Last synchronized" line). Write "No backlog impact." if there is none.
- Unless the report is itself the backlog-hygiene iteration, end that section with one line stating that the task still needs a final backlog-hygiene iteration.
- Propose only what the task's own evidence supports. Do not propose new ideas or new items.
- The owner accepts or rejects each proposal. Only when the owner instructs it in a later iteration, apply exactly the accepted edits to the backlog file, update its "Last synchronized" line, and report the resulting diff. Never apply a proposal on your own.
- If the project has no backlog file, skip this section.
<!-- pitask-backlog:end -->
