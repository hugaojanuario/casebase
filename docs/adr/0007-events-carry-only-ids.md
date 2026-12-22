# 7. Events carry only IDs

- **Status:** Accepted
- **Date:** 2026-12-22

## Context

An event can carry the full state of the case, or only say which case changed.

## Decision

The payload has only IDs (event notification). The consumer reads the current state from the owner: the worker from the database it shares with the API, and `triage-service` from its own schema.

Contracts live in `libs/event-contracts`, inside an envelope with `eventId`, `type`, `version` and `occurredAt`. A breaking change creates a new topic (`.v2`).

## Alternatives considered

- **Full state in the event:** consumers would not need to read back, but ticket text would be copied to Kafka logs and dead letters, where redaction rules added later cannot reach it. Old events would also overwrite newer data when they arrive out of order.

## Consequences

- **Positive:** small messages, no sensitive text in Kafka, and late or repeated events always lead to the current state.
- **Negative:** one extra read per event, and the history of changes cannot be rebuilt from the topics.
