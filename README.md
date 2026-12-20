# casebase

> AI-powered support memory. Every resolved ticket becomes context your AI assistant can use on the next one.

![Status](https://img.shields.io/badge/status-early%20development-orange)
![Java](https://img.shields.io/badge/Java-21-blue)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-brightgreen)
![License](https://img.shields.io/badge/license-MIT-lightgrey)

## The problem

Production support means jumping between Java, Angular, PHP, Oracle and SQL Server systems every day. The context needed to fix a ticket (how a module works, what broke before, which query solves it) is scattered or lives only in someone's head, and it has to be explained to the AI assistant again on every ticket.

## What casebase does

- **Knowledge base:** systems, modules, resolved tickets (cases), table schemas and saved queries.
- **MCP server:** Claude Code queries the knowledge base on its own: similar cases, module context, table schemas.
- **AI triage:** for a new ticket, suggests the likely stack, similar past cases, suspect files and the probable root cause.
- **Evaluation:** measured numbers on how often search and triage get it right.

Built to be used every day in real support work, not as a toy project.

## Architecture (target)

```mermaid
flowchart LR
    CC[Claude Code] -- MCP --> API[knowledge-api]
    CC -- MCP --> TR[triage-service]
    API -- outbox --> K[(Kafka)]
    K --> WK[knowledge-worker]
    K <--> TR
    TR -- search --> API
    API & WK & TR --> PG[(PostgreSQL + pgvector)]
    API & WK & TR --> AI[Ollama / Amazon Bedrock]
```

## Tech stack

Java 21 · Spring Boot 4.2 · Spring AI 2.1 (MCP) · PostgreSQL + pgvector · Apache Kafka · Redis · Resilience4j · Ollama / Amazon Bedrock · Testcontainers · Docker Compose · Terraform · AWS (ECS Fargate, RDS, S3) · Datadog · GitHub Actions · k6

## Roadmap

| Stage | Scope | Status |
|---|---|---|
| 0 | Foundation: multi-module build, CI, local infra | 🚧 In progress |
| 1 | Knowledge base: domain, REST API, Markdown import, redaction, full-text search | ⏳ Planned |
| 2 | MCP server and daily use | ⏳ Planned |
| 3 | Public dataset and hybrid semantic search (pgvector + RRF) | ⏳ Planned |
| 4 | Event-driven indexing with Kafka (outbox, idempotency, DLQ) | ⏳ Planned |
| 5 | AI triage service (Spring AI, Resilience4j, Redis cache) | ⏳ Planned |
| 6 | AI evaluation (golden dataset, hit@5, LLM-as-judge) | ⏳ Planned |
| 7 | Observability with Datadog | ⏳ Planned |
| 8 | AWS with Terraform | ⏳ Planned |
| 9 | Load testing and final polish | ⏳ Planned |

Full architecture and roadmap (pt-BR): [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)

## Data privacy

This repository is public and contains **no company data**.

- **Demo:** runs on public data: issues and pull requests from open-source projects, plus public sample schemas (Oracle HR, SQL Server AdventureWorks).
- **Work use:** runs locally with a separate configuration, data stored outside the repository, a local LLM, and automatic redaction of sensitive data (emails, CPF/CNPJ, IPs, credentials).

## Getting started

Requirements: Java 21 and Docker.

```bash
git clone https://github.com/hugaojanuario/casebase.git
cd casebase
./mvnw verify
```

More setup steps will be added as the project grows.

## License

[MIT](LICENSE)
