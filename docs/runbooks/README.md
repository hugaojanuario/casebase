# Runbooks

One page for each alert defined in [infra/datadog](../../infra/datadog). Every page has the same order: impact, confirm, common causes, fix, and how to know it is over.

| Alert | Runbook |
|---|---|
| High error rate | [error-rate.md](error-rate.md) |
| Kafka consumer falling behind | [consumer-lag.md](consumer-lag.md) |
| Dead letter | [dead-letters.md](dead-letters.md) |
| Triage is slow | [triage-latency.md](triage-latency.md) |
| Daily cost of language models | [llm-cost.md](llm-cost.md) |
| Search SLO burning | [search-slo.md](search-slo.md) |

Commands assume the demo environment: `DC="docker compose -f infra/docker/compose.yaml"`.
