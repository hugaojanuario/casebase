# Datadog as code

Dashboards, monitors and the search SLO. Each monitor links to its [runbook](../../docs/runbooks).

```bash
export DD_API_KEY=... DD_APP_KEY=...
cd infra/datadog
terraform init
terraform apply -var env=demo -var 'notify=@slack-support'
```

To send data, start the demo with the agent:

```bash
DD_API_KEY=... docker compose -f infra/docker/compose.yaml -f infra/docker/compose.datadog.yaml --profile apps up -d --build
```

## Simulating an incident

1. `docker compose -f infra/docker/compose.yaml stop ollama`
2. Register a case and ask for a triage. The triage answers `degraded: true`, and the case goes to the DLQ after the retries.
3. The *Dead letter* alert fires. Follow [dead-letters.md](../../docs/runbooks/dead-letters.md).
