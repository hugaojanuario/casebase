# 8. Triage by request and by event

- **Status:** Accepted
- **Date:** 2026-12-22

## Context

A triage takes seconds, because a language model writes it. There are two needs: someone waiting for one answer inside Claude Code, and a batch of imported tickets nobody is waiting for.

## Decision

`triage-service` has two entries over the same `TriagePipeline`:

- **Synchronous:** `POST /triages` and the MCP tool `triage_ticket`.
- **Asynchronous:** `ticket.opened` is consumed one at a time, and `ticket.triaged` announces the result.

The consumer commits the offset only after `ticket.triaged` is confirmed. When an event repeats, the triage that already exists is kept and only the announcement is sent again, so this flow needs neither an outbox nor a table of processed events.

## Alternatives considered

- **Only events:** the assistant would have to poll for the result.
- **Only requests:** a batch would keep hundreds of connections open and compete with the person who is waiting.

## Consequences

- **Positive:** the batch advances at the pace of the model, and lag shows how much is left.
- **Negative:** `ticket.triaged` may be sent twice; consumers must accept it.
