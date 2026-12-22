# 10. One Kafka node on ECS instead of MSK

- **Status:** Accepted
- **Date:** 2026-12-22

## Context

The AWS environment is a demo that lives for a few hours and is destroyed. It needs Kafka for real, but not durable data or high availability.

## Decision

One Kafka node in KRaft mode runs on ECS Fargate, in the same task as Redis. Its data disappears with the task.

This is acceptable because Kafka is not the source of any data here. Cases live in PostgreSQL, the outbox keeps events that were not sent, and `POST /admin/reindex` creates again the work that was lost.

## Alternatives considered

- **MSK provisioned:** the right choice for production. It charges by the hour for at least two brokers, takes a long time to create, and would be the largest cost of the demo.
- **MSK Serverless:** nothing to size, but also a fixed price per hour, and only IAM authentication.
- **SQS and SNS:** cheap and managed, but the project would have two messaging systems, one local and one in the cloud.

## Consequences

- **Positive:** the same broker, configuration and client code everywhere.
- **Negative:** restarting the task loses messages in flight. After that, run a reindex. Moving to production means changing `KAFKA_SERVERS`, authentication and the replication factor.
