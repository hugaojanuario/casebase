# 6. Transactional outbox with a polling publisher

- **Status:** Accepted
- **Date:** 2026-12-22

## Context

Registering a case must save it and announce it. Writing to PostgreSQL and to Kafka in the same request is not atomic: a crash between the two loses the event, or announces a case that was rolled back.

## Decision

The event is inserted into the `outbox` table in the same transaction as the case. A scheduled publisher in `knowledge-api` reads pending rows with `FOR UPDATE SKIP LOCKED`, sends them, and marks them only after Kafka confirms. Published rows are removed after 7 days.

Delivery is at least once. Consumers record the event ID in `processed_events` and ignore repeated ones.

## Alternatives considered

- **Debezium reading the WAL:** lower latency and no polling, but it needs Kafka Connect, logical replication and one more thing to operate. Too much for this volume.
- **Kafka transactions:** they do not cover the database.
- **Sending after commit:** simple, but a crash in between loses the event.

## Consequences

- **Positive:** no lost events, and registering a case works while Kafka is down.
- **Negative:** up to 500 ms of extra delay, and a query every 500 ms even when idle.
- With more than one API instance, two publishers may send events of the same case out of order. This is harmless because events carry only IDs ([ADR 0007](0007-events-carry-only-ids.md)).
