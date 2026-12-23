# 17. One command for a ticket, and the rest is optional

- **Status:** Accepted
- **Date:** 2026-12-23

## Context

The project grew many tools, pages and services. A developer had to know which to call, and to remember to save the case at the end. What gives value is smaller: the solved tickets, found from inside Claude Code.

## Decision

- **One entry:** the `/chamado` skill receives the number, the text and the attachments, searches, finds the cause, asks whether to fix or only map, and saves the case.
- **One record:** the full ticket report that was already in use, with a table and numbered sections, is read by its own parser. Discarded queries and hypotheses go to the lessons and are never saved as solutions.
- **Saved without asking again:** also when the ticket is still open. The status and the unconfirmed cause are written in the case, and saving the same number replaces it.
- **Light by default:** the work environment starts without the triage service and without a chat model. The `triage` profile brings them back.

## Alternatives considered

- **Removing the optional parts:** less code, but they work, are tested and cost nothing when off.
- **Sending the attachments to the server:** they could be searched later, but they hold personal data, and the assistant already reads them on the computer of the developer.

## Consequences

- **Positive:** nothing to learn besides one command, and the base grows with normal use.
- **Negative:** open tickets are also found by the search, so the assistant must read their status. Without the triage service the evidence takes several calls instead of one.
