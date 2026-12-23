# casebase

[Leia em português](README.pt-BR.md)

> AI-powered support memory. Every resolved ticket becomes context your AI assistant can use on the next one.

![Status](https://img.shields.io/badge/status-demo%20ready-brightgreen)
![Java](https://img.shields.io/badge/Java-21-blue)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-brightgreen)
![CI](https://github.com/hugaojanuario/casebase/actions/workflows/ci.yml/badge.svg)
![License](https://img.shields.io/badge/license-MIT-lightgrey)

## The problem

Production support means jumping between Java, Angular, PHP, Oracle and SQL Server systems every day. The context needed to fix a ticket (how a module works, what broke before, which query solves it) is scattered or lives only in someone's head, and it has to be explained to the AI assistant again on every ticket.

## What casebase does

- **Knowledge base:** systems, modules, resolved tickets (cases), table schemas and saved queries.
- **MCP server:** Claude Code queries the knowledge base on its own: similar cases, module context, table schemas.
- **Documentation and code:** imports Markdown in any format, and reads the repositories of the team every hour to know which file does what.
- **Your assistant is the engine:** each developer connects their own Claude Code with a personal key. The server gives the evidence, and no paid model is needed.
- **Admin panel:** import, repositories, modules, access keys and status in the browser.
- **AI triage:** for a new ticket, suggests the likely stack, similar past cases, suspect files and the probable root cause.
- **Evaluation:** measured numbers on how often search and triage get it right.

## Architecture

```mermaid
flowchart LR
    CC[Claude Code] -- MCP --> API[knowledge-api]
    CC -- MCP --> TR[triage-service]
    UI[Angular UI] --> API & TR
    GH[GitHub webhook] --> TR
    API -- outbox --> K[(Kafka)]
    K --> WK[knowledge-worker]
    K <--> TR
    TR -- search --> API
    API & WK & TR --> PG[(PostgreSQL + pgvector)]
    API & TR --> R[(Redis)]
    API & WK & TR --> AI[Ollama / Amazon Bedrock]
```

- A case is saved together with its event (outbox), so nothing is lost if Kafka is down. The worker creates the vectors at its own pace, ignores repeated events and sends what keeps failing to a dead letter topic.
- Search joins vectors with exact terms (identifiers, error codes) through Reciprocal Rank Fusion.
- Triage still answers when the language model is down: it returns similar cases and files, marked as degraded.

Java 21 · Spring Boot 4.2 · Spring AI 2.1 (MCP) · PostgreSQL + pgvector · Apache Kafka · Redis · Resilience4j · Ollama / Amazon Bedrock · Angular · Testcontainers · Terraform · AWS (ECS Fargate, RDS, S3) · Datadog · GitHub Actions · k6

## Daily use

```
/chamado 12345 <text of the ticket, screenshots and documents>
```

Claude Code searches similar cases, finds the cause in your local code, asks whether to fix it or only map it, and saves the case. The setup is in [Getting started](docs/start.md) (in Portuguese).

## Run the full demo

Requirements: Docker with about 8 GB of memory, `curl` and `jq`. The first start downloads around 3 GB of models.

```bash
git clone https://github.com/hugaojanuario/casebase.git && cd casebase
docker compose -f infra/docker/compose.yaml --profile apps up -d --build
hacks/smoke-test.sh      # registers a case, waits for the index, searches and triages a ticket
```

Every change to the environment runs this same command from zero in [CI](.github/workflows/demo.yml).

**Little memory?** When Docker has less than 8 GB, the models do not fit and the cases are never indexed. Create `infra/docker/.env` with `EMBEDDING_PROVIDER=none`, `CHAT_PROVIDER=none` and `JAVA_TOOL_OPTIONS=-Xmx256m`: the search uses only the words, and Claude Code makes the diagnosis. On a Mac, the native Ollama takes less: use `OLLAMA_URL=http://host.docker.internal:11434`.

| | |
|---|---|
| UI | http://localhost:8088 (API key `change-me`) |
| Knowledge API and MCP | http://localhost:8080/swagger-ui.html |
| Triage API and MCP | http://localhost:8082/swagger-ui.html |
| Kafka UI | http://localhost:8085 |

Connect Claude Code:

```bash
claude mcp add --transport http casebase http://127.0.0.1:8080/mcp --header "X-API-Key: change-me"
claude mcp add --transport http casebase-triage http://127.0.0.1:8082/mcp --header "X-API-Key: change-me"
```

Build and test everything with `./mvnw verify` (Java 21 and Docker). To load public issues, see [eval/README.md](eval/README.md).

## Measured numbers

Public data: 1,878 solved issues from Keycloak (Java), NG-ZORRO (Angular), Open Source Point of Sale and GLPI (PHP). Reports are in [eval/reports](eval/reports).

**Search**, 40 questions, half in Portuguese, over issues in English:

| | recall@5 | right case first | MRR@10 | p50 |
|---|---|---|---|---|
| Full-text | 0.425 | 0.200 | 0.286 | 110 ms |
| Vector (bge-m3) | 0.975 | 0.775 | 0.867 | 620 ms |
| Hybrid | 0.975 | 0.775 | 0.867 | 478 ms |

The first hybrid version matched every word and was *worse* than vectors alone (MRR 0.551). Now the text side only looks at exact terms: it ties with vectors here.

**Suspect files**, 60 issues opened after the knowledge base was closed, no language model:

| | a changed file in the top 5 | triage p50 |
|---|---|---|
| Only files of similar cases | 16.7% | 788 ms |
| With the code map | 23.3% | 3,140 ms |
| With the code map, query fixed | 26.7% | 765 ms |

`EXPLAIN ANALYZE` showed PostgreSQL parsing the ticket again for each of the 11,336 files. One `materialized` and a cheaper ranking function made triage four times faster.

**Triage with small local models**, the same 60 issues, on a GitHub Actions runner without GPU:

| | a changed file in the top 5 | probable cause, 1 to 5 | p50 |
|---|---|---|---|
| Search only | 26.7% | - | 2.9 s |
| qwen2.5:3b, prompt v1 | 30.0% | 2.8 | 26.7 s |
| qwen2.5:3b, prompt v2 | 26.7% | 2.5 | 42.4 s |
| llama3.2:3b, prompt v2 | 33.3% | not scored, it is the judge | 25.0 s |

The stack was right in 98.3% of the tickets, always decided by the search. Models of this size add little: the best one found 4 more issues than search alone, too few to call it better. The second prompt did not help, so `triage-v1` stays the default. Today the value is in the search and in the similar cases, not in the written diagnosis.

**Indexing**: with synchronous indexing the caller waited for the vectors, 1.3 cases per second. Through Kafka the API accepted the 1,878 cases in 14 s, and the worker finished them in 16 minutes of active time, with nothing in the dead letter topics.

**Load**, 5 simultaneous users on a GitHub Actions runner without GPU, 300 cases ([details](load-tests/README.md)):

| | p50 | p95 | p99 | requests/s |
|---|---|---|---|---|
| Hybrid search, no cache | 305 ms | 376 ms | 429 ms | 15.7 |
| Hybrid search, with cache | 91 ms | 138 ms | 304 ms | 50.3 |
| MCP search tool, with cache | 88 ms | 133 ms | 153 ms | 53.9 |

The 40 questions repeat, so the cached rows are the best case. The goal of 99% below 300 ms is still missed, by 4 ms with cache.

Except where noted, measured on a MacBook with 8 GB, on battery and shared with other work. Read the times as orders of magnitude.

## Known limitations

- The search questions were written by an AI assistant playing a support analyst, not taken from real tickets.
- The code map comes from the current version of each repository, so it may already contain files created by the fixes under test.
- The model that scores the probable cause is small and was not validated against human scores yet. The [procedure](eval/README.md) is ready.
- The [Datadog](infra/datadog) and [AWS](docs/aws.md) code passes `terraform validate`, but was never applied to a real account.
- Each person has a key, but everyone reads everything: there are no permissions by system or repository.
- The diagnosis made by a connected Claude Code was not measured yet. The numbers above are of the search and of the small models of the server.
- Redaction uses patterns and a list of terms. It reduces the risk, but does not replace reviewing what you register.

## Data privacy

This repository is public and contains **no company data**.

- **Demo:** runs on public data: issues and pull requests from open-source projects, plus public sample schemas (Oracle HR, SQL Server AdventureWorks).
- **Work use:** runs locally with a separate configuration, data stored outside the repository, a local LLM, and automatic redaction of sensitive data (emails, CPF/CNPJ, IPs, credentials).

## Decisions

The reasons behind the main choices are in [docs/adr](docs/adr): [package by domain](docs/adr/0003-package-by-domain.md), [pgvector with own SQL](docs/adr/0004-pgvector-with-own-sql.md), [hybrid search](docs/adr/0005-hybrid-search-with-rrf.md), [outbox with polling](docs/adr/0006-outbox-with-polling.md), [events with only ids](docs/adr/0007-events-carry-only-ids.md), [sync and async triage](docs/adr/0008-sync-and-async-triage.md), [models behind one interface](docs/adr/0009-models-behind-one-interface.md), [Kafka on AWS](docs/adr/0010-kafka-on-aws.md) and [network without NAT](docs/adr/0011-aws-network-without-nat.md).

More, in Portuguese: [architecture and roadmap](docs/ARCHITECTURE.md), [work mode](docs/work-mode.md), [team mode](docs/team-mode.md), [case format](docs/case-format.md), [GitHub webhook](docs/github-webhook.md) and [runbooks](docs/runbooks/README.md).

## License

[MIT](LICENSE)
