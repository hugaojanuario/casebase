# casebase — Arquitetura e Roadmap

> Memória de sustentação com IA: guarda o contexto dos sistemas e os chamados já resolvidos, entrega esse contexto ao Claude via MCP e faz a triagem de chamados novos.

Documento vivo. Toda decisão importante vira um ADR em `docs/adr/`. Se escolher outro nome para o repo, troque `casebase` em tudo.
 
---

## 1. Problema e solução

**Problema:** na sustentação chegam chamados de Java, Angular, PHP, Oracle e SQL Server. O contexto (como o módulo funciona, o que já quebrou antes, que query resolve) está espalhado ou só na sua cabeça. A cada chamado você explica tudo de novo para o Claude.

**Solução:**

1. **Base de conhecimento:** sistemas, módulos, chamados resolvidos (casos), schemas de tabelas e queries salvas.
2. **Servidor MCP:** o Claude Code consulta essa base sozinho.
3. **Triagem com IA:** para um chamado novo, devolve a stack provável, casos parecidos, arquivos suspeitos e a causa provável.
4. **Avaliação:** números medidos de quanto a busca e a triagem acertam.

**Pitch de entrevista (meta):**
"Construí e uso todo dia uma ferramenta que dá contexto ao meu assistente de IA na sustentação. Ela acerta o arquivo do bug no top 5 em X% dos casos, com p95 de Y ms, roda na AWS com Kafka e é monitorada no Datadog."
 
---

## 2. Regras do projeto

1. **Repo público, zero dado da empresa.** Nada de código, nome de sistema, tabela, cliente, chamado ou query real no Git: nem em teste, nem em print, nem em commit antigo.
2. **Dois modos de uso:**

   | | Modo demo (público) | Modo trabalho (local) |
      |---|---|---|
   | Dados | issues e PRs de projetos open source + schemas de exemplo | seus chamados, redigidos |
   | Onde roda | local e AWS | na sua máquina, ou num servidor do time ([modo time](team-mode.md)) |
   | IA | Ollama ou Bedrock | Ollama (local) |
   | Onde ficam os dados | banco do compose ou RDS | volume fora do repo (`~/.casebase`) |
   | Configuração | `.env.example` versionado | `.env.work` no `.gitignore` |

   Antes de usar no trabalho, confirme que rodar Docker e Ollama na máquina da empresa é permitido. O que o MCP devolve vai para o Claude, igual ao que você já cola hoje, então vale a mesma política.
3. **Redação automática:** todo conteúdo importado passa pelo `Redactor` (e-mail, CPF, CNPJ, IP, connection string, senha, token e uma lista de termos sua).
4. **Código, commits e nomes em inglês.** Docs de trabalho em português. README final em inglês, com versão pt-BR.
5. **Uma tarefa = uma branch = um PR**, mesmo trabalhando sozinho. Conventional Commits (`feat:`, `fix:`, `test:`, `docs:`, `chore:`).
6. **Escopo pequeno e terminado** vale mais que grande e pela metade. Toda etapa termina com algo funcionando e um número no README.

---

## 3. Como a gente trabalha

1. Eu passo a tarefa: o que criar, por que e quando está pronto.
2. Você implementa numa branch e abre o PR.
3. Você me manda o link do PR (o repo é público, eu leio direto) ou conecta a pasta no app.
4. Eu reviso: o que está bom, o que mudar e por quê. Você ajusta.
5. **Eu só escrevo ou altero código quando você pedir.**
6. Fechou a etapa: marcamos os checkboxes aqui e atualizamos o README.

---

## 4. Stack

| Camada | Escolha | Por quê |
|---|---|---|
| Linguagem | Java 21 (LTS) | LTS com records, pattern matching e virtual threads |
| Framework | Spring Boot 4.x | padrão de mercado e base do Spring AI 2 |
| IA no Java | Spring AI 2.x | ChatClient, EmbeddingModel, saída estruturada e servidor MCP por anotação (`@McpTool`) |
| Banco | PostgreSQL + pgvector | relacional, vetor e full-text no mesmo banco. O RDS suporta |
| Acesso a dados | Spring Data JPA + JdbcClient | JPA no CRUD, SQL escrito à mão na busca híbrida |
| Migrações | Flyway | schema versionado |
| Mensageria | Apache Kafka (KRaft) + Spring Kafka | eventos, retry e DLQ |
| Cache | Redis | cache de embeddings e de respostas do LLM |
| Resiliência | Resilience4j | timeout, retry e circuit breaker |
| IA local | Ollama (`bge-m3` para embeddings + um modelo de chat pequeno) | grátis, e os dados não saem da máquina |
| IA na nuvem | Amazon Bedrock (Claude + Titan Embeddings V2) | IA gerenciada na AWS |
| Testes | JUnit 5, AssertJ, Mockito, Testcontainers, ArchUnit | testes com banco e Kafka de verdade. ArchUnit garante as camadas |
| Build | Maven multi-módulo (com wrapper) | o mais usado em banco e ERP |
| Local | Docker Compose | ambiente inteiro com um comando |
| Observabilidade | Datadog | APM, logs, métricas, lag do Kafka, monitors e SLO |
| Infra | Terraform + AWS (ECS Fargate, RDS, S3, ECR, Secrets Manager, Bedrock) | infra como código |
| CI/CD | GitHub Actions | build, testes, scan de segredos e deploy com OIDC |
| Carga | k6 | p50, p95 e p99 medidos |
| Front (bônus) | Angular | UI simples. Você já usa no trabalho |

Versões exatas: sempre a última estável no start.spring.io no momento de criar cada módulo.
 
---

## 5. Arquitetura final

```mermaid
flowchart LR
    CC[Claude Code de cada dev]
    UI[Painel Angular]
    GIT[Repositórios Git]
    IMP[github-importer]
 
    subgraph KN[Contexto Knowledge]
        API[knowledge-api<br/>REST + MCP]
        WK[knowledge-worker]
    end
 
    subgraph TG[Contexto Triage]
        TR[triage-service<br/>REST + MCP]
    end
 
    K[(Kafka)]
    PG[(PostgreSQL + pgvector<br/>schemas knowledge e triage)]
    R[(Redis)]
    ST[(S3 ou disco local)]
    AI[Ollama ou Bedrock<br/>chat + embeddings]
    DD[Datadog Agent]
 
    CC -- MCP --> API
    CC -- MCP --> TR
    UI -- REST --> API
    UI -- REST --> TR
    GIT -- último commit --> WK
    IMP -- REST --> API
    IMP -- eventos --> K
    API -- outbox --> K
    K --> WK
    K <--> TR
    API --> PG
    WK --> PG
    TR --> PG
    API --> ST
    API --> AI
    WK --> AI
    TR --> AI
    API --> R
    TR --> R
    TR -- busca HTTP --> API
    DD -.-> API & WK & TR & K
```

### Componentes

| Componente | Responsabilidade |
|---|---|
| `knowledge-api` | dono dos dados de conhecimento. CRUD, importação de `.md`, busca híbrida, servidor MCP de contexto |
| `knowledge-worker` | consome eventos e faz o trabalho pesado: redação, chunking, embeddings e indexação |
| `triage-service` | triagem de chamados (síncrona por HTTP/MCP e assíncrona por Kafka), com dados próprios |
| `ui` | painel web: busca, triagem, importação de `.md`, repositórios, módulos, chaves e status. Também é a porta única do MCP |
| `github-importer` | ferramenta (CLI) que transforma issues e PRs públicos em casos e gera o dataset de avaliação |
| `eval-runner` | roda a avaliação e gera relatórios versionados |

### Quem raciocina

Com um dev conectado, quem dá o diagnóstico é o Claude dele: o servidor só entrega as evidências (`get_ticket_context`). O modelo do servidor fica para o que chega sem ninguém na frente, como o webhook do GitHub. Motivos no [ADR 0012](adr/0012-the-assistant-of-the-developer-as-engine.md).

### Por que esses limites

- **API e worker são o mesmo contexto** (mesmo banco, dois processos). A API responde rápido. O worker faz o pesado no ritmo do Kafka.
- **Triage é outro contexto,** com schema próprio. Só fala com Knowledge por HTTP e nunca lê o schema do outro.
- **Sem dependência circular:** Triage depende de Knowledge, nunca o contrário. Por isso cada um expõe o próprio servidor MCP.
- **Triagem com duas entradas:** síncrona (HTTP/MCP, quando você está esperando a resposta) e assíncrona (Kafka, para triagem em lote).
- **Toda IA fica atrás de uma porta (interface):** troca Ollama por Bedrock só com o profile, sem mexer no domínio.

---

## 6. Fluxos principais

### 6.1 Registrar um caso (a partir da Etapa 4)

```mermaid
sequenceDiagram
    participant S as Skill fechar-chamado
    participant A as knowledge-api
    participant DB as PostgreSQL
    participant K as Kafka
    participant W as knowledge-worker
    participant E as Embeddings
 
    S->>A: register_case(markdown) via MCP
    A->>A: parse + redação
    A->>DB: salva caso + evento na outbox (mesma transação)
    A-->>S: caseId
    A->>K: publicador da outbox envia case.registered
    K->>W: case.registered
    W->>DB: lê o caso
    W->>E: gera embeddings dos chunks
    W->>DB: salva chunks + status INDEXED
```

### 6.2 Triagem síncrona (Etapa 5)

```mermaid
sequenceDiagram
    participant C as Claude Code
    participant T as triage-service
    participant A as knowledge-api
    participant L as LLM
 
    C->>T: triage_ticket(descrição) via MCP
    T->>T: classifica a stack
    T->>A: busca casos parecidos + code map
    A-->>T: casos + arquivos candidatos
    T->>L: prompt com contexto (saída estruturada)
    L-->>T: causa provável, arquivos, confiança
    T->>T: salva triagem (tokens, latência, custo)
    T-->>C: resultado
```
 
---

## 7. Modelo de dados

### Schema `knowledge`

| Tabela | Campos principais |
|---|---|
| `systems` | id, name, description |
| `modules` | id, system_id, name, description, stack, paths |
| `cases` | id, external_ref, title, symptom, root_cause, solution, stack, module_id, tags, files_changed, status, source, registered_by, resolved_at, created_at |
| `case_queries` | id, case_id, dialect, sql, description |
| `saved_queries` | id, title, dialect, sql, description, tags |
| `table_schemas` | id, database_kind (ORACLE, SQLSERVER, POSTGRES), owner, table_name, columns (jsonb), description |
| `code_files` | id, repo, path, language, symbols, summary |
| `code_contents` | code_file_id, content (fonte mascarado) |
| `documents` | id, repo, path, title, content, registered_by |
| `repositories` | id, name, url, branch, status, error, commit_id, code_files, documents, synced_at |
| `access_keys` | id, name, key_hash, last_used_at, revoked_at |
| `github_app` | app_id, slug, owner, private_key (encrypted) |
| `profile_photos` | owner, content_type, content |
| `chunks` | id, source_type, source_id, content, tsv (tsvector), embedding vector(1024), embedding_model, metadata (jsonb) |
| `outbox` | id, aggregate_type, aggregate_id, event_type, payload (jsonb), created_at, published_at |
| `processed_events` | event_id, consumer, processed_at |

`embedding_model` em cada chunk: trocou de modelo, reindexa tudo. Vetores de modelos diferentes não se misturam.

### Schema `triage`

| Tabela | Campos principais |
|---|---|
| `tickets` | id, description, source, external_ref, created_at |
| `triages` | id, ticket_id, predicted_stack, similar_case_ids, suspect_files (jsonb), probable_cause, confidence, model, prompt_version, input_tokens, output_tokens, latency_ms, cost_usd, created_at |
| `eval_runs` | id, dataset_version, config (jsonb), metrics (jsonb), created_at |

Na AWS os dois schemas ficam na mesma instância RDS (por custo), com um usuário de banco por serviço.
 
---

## 8. Eventos (Kafka)

Envelope (JSON):

```json
{
  "eventId": "uuid",
  "type": "case.registered",
  "version": 1,
  "occurredAt": "2026-12-19T21:00:00Z",
  "payload": { "caseId": "..." }
}
```

O payload leva só IDs (notificação de evento). Quem consome busca o estado atual. O contexto de trace vai nos headers do Kafka (o agente do Datadog propaga sozinho).

| Tópico | Produtor | Consumidor | Chave | Quando |
|---|---|---|---|---|
| `casebase.case.registered.v1` | knowledge-api (outbox) | knowledge-worker | caseId | caso criado ou editado |
| `casebase.document.registered.v1` | knowledge-api e worker (outbox) | knowledge-worker | documentId | documento criado ou editado |
| `casebase.repo.sync-requested.v1` | knowledge-api (outbox) | knowledge-worker | repositoryId | repositório cadastrado, botão ou a cada hora |
| `casebase.repo.updated.v1` | github-importer | knowledge-worker | repo | reindexar o code map |
| `casebase.reindex.requested.v1` | knowledge-api (admin) | knowledge-worker | sourceId | troca de modelo de embedding |
| `casebase.ticket.opened.v1` | github-importer | triage-service | ticketId | triagem em lote |
| `casebase.ticket.triaged.v1` | triage-service | notifier (bônus) | ticketId | resultado pronto |
| `<tópico>.dlq` | Spring Kafka | você (reprocessar) | mesma | falhou depois dos retries |

Garantias: outbox (não perde evento), consumidor idempotente (não processa duas vezes), chave por agregado (ordem por caso).
 
---

## 9. Ferramentas MCP

| Servidor | Tool | Faz | Etapa |
|---|---|---|---|
| knowledge | `search_similar_cases(query, stack?, limit)` | casos parecidos com score e resumo | 2 (full-text), 3 (híbrida) |
| knowledge | `get_case(id)` | caso completo | 2 |
| knowledge | `get_module_context(system, module)` | descrição, stack, caminhos, casos recentes e queries | 2 |
| knowledge | `get_table_schema(database, table)` | colunas, tipos e descrição | 2 |
| knowledge | `search_saved_queries(query, dialect?)` | queries salvas | 2 |
| knowledge | `register_case(markdown)` | importa um caso (com redação) | 2 |
| knowledge | `search_code(query, repo?, limit)` | arquivos do mapa de código | 11 |
| knowledge | `read_code_file(repo, path, firstLine?)` | fonte guardado no servidor, para quem não tem o repositório | 11 |
| knowledge | `search_documents(query, limit)`, `get_document(id)` | documentação dos sistemas | 11 |
| knowledge | `register_document(path, markdown)` | salva documentação (com redação) | 11 |
| triage | `get_ticket_context(description, repo?)` | evidências do chamado, sem modelo: quem conclui é o Claude do dev | 11 |
| triage | `triage_ticket(description)` | stack, casos, arquivos suspeitos, causa provável e confiança, pelo modelo do servidor | 5 |

A descrição de cada tool é o "prompt" que o Claude lê para decidir quando usá-la. Ela merece o mesmo cuidado do código.
 
---

## 10. Estrutura do repositório

```
casebase/
├── pom.xml                      # parent: BOMs, versões e plugins
├── README.md
├── docs/
│   ├── ARCHITECTURE.md          # este arquivo
│   ├── case-format.md           # formato do .md de caso
│   ├── adr/                     # decisões de arquitetura
│   └── runbooks/                # um por alerta do Datadog
├── libs/
│   ├── event-contracts/         # envelope + eventos v1
│   ├── code-map/                # nomes pesquisáveis de um arquivo fonte
│   └── service-commons/         # segurança, redação, cache e erros comuns
├── knowledge/
│   ├── knowledge-core/          # domínio, casos de uso e persistência (Etapa 4)
│   ├── knowledge-api/           # REST + MCP
│   └── knowledge-worker/        # consumidores Kafka (Etapa 4)
├── triage/
│   └── triage-service/          # Etapa 5
├── tools/
│   ├── github-importer/         # Etapa 3
│   └── eval-runner/             # Etapa 6
├── eval/
│   ├── datasets/
│   └── reports/
├── infra/
│   ├── docker/                  # compose.yaml, compose.work.yaml
│   ├── datadog/                 # dashboards, monitors e SLO (Etapa 7)
│   └── terraform/               # Etapa 8
├── load-tests/                  # k6 (Etapa 9)
├── ui/                          # Angular (Etapa 10)
└── .github/workflows/
```

Até a Etapa 3 o Knowledge é um módulo só (`knowledge-api`), com pacotes bem separados. Na Etapa 4 extraímos o `knowledge-core`. Esse refactor é de propósito e mostra a evolução no histórico do Git.

### Pacotes (por domínio)

```
dev.casebase.knowledge
├── domain/<entidade>/     # controller, dtos, enums, repository, service e a própria entidade
├── config/
├── infra/                 # embeddings, storage: técnica, sem regra de negócio
├── mcp/                   # tools, prompts e resources
└── messaging/             # Kafka
```

O plano original era hexagonal. A troca e o motivo estão no [ADR 0003](adr/0003-package-by-domain.md). O ArchUnit confere os limites: nada depende de controller, `infra` não conhece `domain`, serviço não conhece a web e entidade não usa Spring.

---

## 11. Roadmap por etapas

Estimativas grosseiras, em ritmo de meio período. Sem pressa: só passa para a próxima etapa quando a anterior estiver pronta de verdade.

### Onde paramos

O código das etapas 0 a 9 está pronto e testado, a etapa 10 tem UI, webhook do GitHub e prompts/resources MCP, e a etapa 11 trouxe o modo time. O que falta depende de você, porque exige conta, uso real ou julgamento humano:

- **Uso real:** duas semanas de diário (Etapa 2).
- **Avaliação:** dar as 20 notas humanas que validam o juiz (Etapa 6, passo a passo em `eval/README.md`).
- **Datadog:** criar a conta, aplicar `infra/datadog` e simular o incidente com prints (Etapa 7). O Terraform passa no `validate`, mas nunca foi aplicado.
- **AWS:** criar a conta e rodar `make up` (Etapa 8). O mesmo vale aqui: validado, nunca aplicado.
- **Portfólio:** GIF da demo e post no LinkedIn (Etapa 9).

### Etapa 0 — Fundação (~1 semana)

**Objetivo:** repo de pé, build e CI verdes, banco subindo no Docker.

- [x] Criar repo público `casebase`: README mínimo, licença MIT e `.gitignore` (Maven, IntelliJ, VS Code, Node, Terraform, `data/`, `.env*` exceto `.env.example`)
- [ ] Ativar secret scanning e push protection do GitHub e proteger a `main` (PR obrigatório, CI verde). Falta só marcar o CI como obrigatório no ruleset
- [x] Adicionar este arquivo em `docs/ARCHITECTURE.md`
- [x] Parent POM multi-módulo com Maven Wrapper, Java 21 e BOMs do Spring Boot e do Spring AI
- [x] Módulo `knowledge-api` gerado no start.spring.io (Web, Validation, Actuator, Data JPA, Flyway, PostgreSQL, Testcontainers)
- [x] `infra/docker/compose.yaml` com PostgreSQL + pgvector
- [x] GitHub Actions: build + testes em todo PR, mais gitleaks
- [x] ADR 0001 (usar ADRs) e ADR 0002 (monorepo multi-módulo)

**Você aprende:** Maven multi-módulo, BOM, CI, proteção de branch.
**Pronto quando:** `./mvnw verify` verde local e no CI, `docker compose up` sobe o banco e `/actuator/health` responde `UP`.

### Etapa 1 — Base de conhecimento (~2 a 3 semanas)

**Objetivo:** cadastrar e buscar casos, sistemas, módulos, schemas e queries.

- [x] Domínio puro (sem Spring): `System`, `Module`, `Case`, `TableSchema`, `SavedQuery`, `Stack` + testes unitários
- [x] Migrações Flyway das tabelas do schema `knowledge`
- [x] Adaptadores de persistência (JPA) + testes com Testcontainers
- [x] Casos de uso: `RegisterCase`, `GetCase`, `SearchCases`, `RegisterModule`, `RegisterTableSchema`, `SaveQuery`
- [x] REST com validação, paginação, erros em ProblemDetail (RFC 9457) e OpenAPI (springdoc)
- [x] `docs/case-format.md` + `CaseMarkdownParser` (ver Apêndice A). Aceita títulos em PT e EN
- [x] Ajustar a skill `fechar-chamado` para gerar o .md nesse formato
- [x] `Redactor` com regras configuráveis + testes parametrizados (um caso de teste por tipo de dado sensível)
- [x] Porta `DocumentStorage` (guarda o .md original) com adaptador de disco local
- [x] Busca full-text no Postgres (tsvector + índice GIN)
- [x] Teste ArchUnit das camadas

**Você aprende:** DDD tático, hexagonal na prática, Flyway, Testcontainers, full-text no Postgres.
**Pronto quando:** `POST /cases/import` com um .md salva o caso redigido e `GET /cases/search?q=` encontra.

### Etapa 2 — Servidor MCP e uso diário (~1 semana)

**Objetivo:** o Claude Code consultando a base. **A partir daqui você já usa no trabalho.**

- [x] Starter do servidor MCP do Spring AI (WebMVC, transporte Streamable HTTP, escutando só em localhost)
- [x] Tools da tabela da seção 9 (as da Etapa 2), cada uma com descrição caprichada
- [x] Autenticação simples por API key
- [x] Testes do adaptador MCP com um cliente MCP de teste
- [ ] Conectar: `claude mcp add --transport http casebase http://localhost:8080/mcp`
- [x] Modo trabalho: `compose.work.yaml`, volume em `~/.casebase` e `.env.work` ignorado
- [x] Skill `fechar-chamado` chamando `register_case` no final
- [x] Diário simples de uso (data, chamado genérico, ajudou ou não) para virar métrica

**Você aprende:** protocolo MCP, desenho de tools para LLM.
**Pronto quando:** 2 semanas de uso real e o diário com os primeiros números.

### Etapa 3 — Dados públicos e busca semântica (~2 a 3 semanas)

**Objetivo:** volume de dados reais e públicos, e uma busca que entende significado, com números.

- [x] Escolher 3 ou 4 repos open source (Java, Angular, PHP) com critério: ativos, com issues ligadas a PRs ("Fixes #123") e tamanho médio
- [x] Schemas de exemplo públicos: Oracle HR e SQL Server AdventureWorks
- [x] `tools/github-importer`: issue fechada + PR mergeado viram um caso (sintoma = issue, solução = PR, arquivos = arquivos alterados). Token via env e respeito ao rate limit
- [x] Code map: indexar caminho, classes, métodos e um resumo de cada arquivo dos repos
- [x] Ollama no compose + `EmbeddingModel` do Spring AI (`bge-m3`, 1024 dimensões)
- [x] Tabela `chunks` com índice HNSW. Chunk por seção do caso
- [x] Busca híbrida: full-text + vetor, combinadas com RRF (Reciprocal Rank Fusion)
- [x] 30 a 50 perguntas com resposta esperada para medir recall@5 e MRR: full-text vs vetor vs híbrida
- [x] ADRs: pgvector com SQL próprio e busca híbrida com RRF

Nesta etapa os embeddings são gerados de forma síncrona. Importar milhares de issues assim vai ficar lento, e é exatamente isso que motiva o Kafka na etapa seguinte.

**Você aprende:** embeddings, busca vetorial, RAG de verdade, como medir busca.
**Pronto quando:** tabela comparativa com números no README.

### Etapa 4 — Kafka e arquitetura orientada a eventos (~2 a 3 semanas)

**Objetivo:** indexação assíncrona e confiável.

- [x] Kafka (KRaft) + Kafka UI no compose
- [x] `libs/event-contracts`: envelope + eventos v1
- [x] Extrair `knowledge-core` e criar `knowledge-worker`
- [x] Outbox: tabela + publicador por polling com `FOR UPDATE SKIP LOCKED`
- [x] Consumidor idempotente (`processed_events`)
- [x] Retry com backoff + DLQ + endpoint de admin para reprocessar a DLQ
- [x] Reindexação: `POST /admin/reindex` publica eventos
- [x] Status do caso: `REGISTERED` → `INDEXED`
- [x] Testes com Testcontainers (Kafka): evento duplicado não indexa duas vezes, falha vai para a DLQ e queda entre o commit e o envio não perde evento
- [x] ADRs: outbox por polling vs Debezium, e eventos só com ID vs estado completo

**Você aprende:** Kafka a fundo (partições, chave, consumer group, offset, lag), outbox, idempotência, DLQ.
**Pronto quando:** importar cerca de 2.000 issues sem travar a API, com tempo e vazão medidos.

### Etapa 5 — Triagem com IA (~2 a 3 semanas)

**Objetivo:** chamado novo vira uma triagem útil.

- [x] Módulo `triage-service` com schema `triage`
- [x] Porta de LLM com adaptadores Ollama (local) e Bedrock (cloud), escolhidos por profile
- [x] Pipeline: classificar a stack → buscar casos parecidos (HTTP na knowledge-api) → montar o contexto → LLM com saída estruturada (record Java) → arquivos suspeitos (histórico dos casos + code map) → causa provável + confiança
- [x] Entrada síncrona (REST + tool MCP `triage_ticket`) e assíncrona (`ticket.opened` → `ticket.triaged`)
- [x] Resilience4j no LLM e na knowledge-api: timeout, retry e circuit breaker. Fallback: devolve só os casos parecidos, sem LLM
- [x] Redis: cache do embedding da consulta e da resposta do LLM (chave = hash de prompt + modelo). Medir o ganho
- [x] Gravar tokens, latência, modelo, versão do prompt e custo estimado por triagem
- [x] Prompt versionado em arquivo (`prompts/triage-v1.st`)
- [x] ADR: triagem síncrona + assíncrona

**Você aprende:** Spring AI ChatClient, saída estruturada, engenharia de prompt, resiliência, cache.
**Pronto quando:** `triage_ticket` funciona no Claude Code e o fallback funciona com o Ollama desligado.

### Etapa 6 — Avaliação da IA (~1 a 2 semanas)

**Objetivo:** provar com números que a IA ajuda.

- [x] Golden dataset com divisão temporal: issues antigas formam a base, recentes formam o teste (sem vazamento)
- [x] Métricas objetivas: acurácia da stack, hit@5 de arquivos (o arquivo alterado de verdade está entre os 5 sugeridos?) e MRR
- [ ] LLM-as-judge para a causa provável: rubrica de 1 a 5, juiz diferente do modelo avaliado, validado contra 20 notas dadas por você (o juiz já rodou, faltam as suas notas)
- [x] `tools/eval-runner` gera relatório JSON + Markdown em `eval/reports/`
- [x] CI roda só as métricas de busca (sem LLM) em PR que mexe em busca ou prompt, e falha se cair mais que X%. A avaliação completa roda manual e o relatório é commitado
- [x] Comparar prompt v1 vs v2 e modelo A vs B

**Você aprende:** avaliação de RAG e LLM, regressão de qualidade em CI.
**Pronto quando:** README com a tabela "baseline vs atual".

### Etapa 7 — Observabilidade com Datadog (~1 a 2 semanas)

**Objetivo:** enxergar o sistema inteiro e ser alertado antes do problema.

- [ ] Conta Datadog (Student Pack, se elegível)
- [x] Datadog Agent no compose, `dd-java-agent` nos serviços e unified service tagging (`env`, `service`, `version`)
- [x] Traces distribuídos: API → Kafka → worker e triage → knowledge → LLM
- [x] Logs em JSON correlacionados com o trace
- [x] Métricas customizadas (Micrometer): tokens, custo, latência do LLM, acerto do cache
- [x] Lag dos consumidores do Kafka (integração do agent ou Data Streams Monitoring)
- [x] Dashboards: visão geral, Kafka e IA
- [x] Monitors: taxa de 5xx, lag alto, DLQ > 0, p95 da triagem e custo diário de LLM
- [x] SLO (exemplo: 99% das buscas abaixo de 300 ms)
- [x] Um runbook em `docs/runbooks/` para cada monitor (isso é sustentação, sua área)

**Você aprende:** APM, tracing distribuído, SLO, alertas acionáveis.
**Pronto quando:** você simula um incidente (derruba o Ollama), recebe o alerta, acha a causa pelo trace e documenta no README com prints.

### Etapa 8 — AWS com Terraform (~3 semanas)

**Objetivo:** tudo na nuvem, subindo e descendo com um comando.

- [ ] Criar a conta AWS **só agora** (o plano Free tem prazo). No primeiro dia: MFA no root, usuário no IAM Identity Center e alerta de budget
- [x] Terraform: state remoto em S3 e módulos `network`, `ecr`, `rds`, `ecs`, `s3`, `secrets`
- [x] Rede sem NAT Gateway (caro): tasks em subnet pública com security group restrito, ou VPC endpoints (ADR)
- [x] RDS PostgreSQL com pgvector, na menor instância
- [x] Adaptador S3 para a porta `DocumentStorage`
- [ ] Bedrock: habilitar os modelos, trocar o profile e reindexar com Titan Embeddings V2 (1024 dimensões)
- [x] Kafka na AWS (ADR): MSK (caro) vs Kafka de um nó em ECS/EC2 para a demo
- [x] ECS Fargate: serviços + Datadog Agent como sidecar
- [x] Segredos no Secrets Manager ou SSM Parameter Store
- [x] GitHub Actions: build da imagem → ECR → deploy no ECS, com OIDC (sem chave fixa)
- [x] `make up` / `make down` (apply e destroy) para ligar só na hora da demo

**Você aprende:** Terraform, ECS, RDS, IAM, OIDC e controle de custo.
**Pronto quando:** sobe do zero com um comando, a demo funciona e o destroy não deixa nada cobrando.

### Etapa 9 — Performance e portfólio (~1 semana)

- [x] k6: cenários de busca, tool MCP e triagem, medindo p50, p95, p99 e vazão (medido no GitHub Actions; falta na AWS)
- [x] Achar e corrigir um gargalo, com antes e depois (achado com `EXPLAIN ANALYZE`, porque o Datadog ainda não foi ligado)
- [ ] README final: problema, GIF da demo, diagrama, como rodar com um comando, números, links dos ADRs e limitações conhecidas
- [ ] Post no LinkedIn contando o problema real e os números

### Etapa 10 — Bônus (opcional)

- [x] UI em Angular: busca, triagem e painel de avaliação
- [x] Webhook do GitHub: issue aberta num fork de demo dispara triagem automática que comenta na issue
- [ ] Avro + Schema Registry nos eventos
- [ ] Datadog LLM Observability (verificar suporte a Java na época)
- [x] MCP resources e prompts
- [ ] OAuth no servidor MCP

### Etapa 11 — Modo time

**Objetivo:** um servidor com o conhecimento do time, e o Claude Code de cada dev como motor. Guia em [team-mode.md](team-mode.md).

- [x] `get_ticket_context` e `search_code`: o diagnóstico fica com o Claude do dev (ADR 0012)
- [x] Chave por dev, com revogação e autoria dos casos (ADR 0013)
- [x] Documentos: importação, busca e tools MCP
- [x] Importação de `.md` antigos em qualquer formato + skill `importar-casos`
- [x] Repositórios lidos pelo servidor e atualizados a cada hora (ADR 0014)
- [x] Painel: importação, repositórios, módulos, acesso e status
- [x] MCP pela mesma porta do painel
- [x] Correção no clone local de cada dev, com `/conectar-repos` (ADR 0016)
- [x] `/chamado`: um comando do texto do chamado ao caso salvo, com o resto opcional (ADR 0017)
- [ ] Plugin do Claude Code com o MCP e as skills, para instalar com um comando
- [ ] Servidor do time com HTTPS (proxy na frente da porta do painel)
- [ ] Medir o diagnóstico feito pelo Claude Code com o mesmo dataset da triagem

---

## 12. Custos e cuidados

- **Etapas 0 a 7 rodam 100% local:** custo zero. Recomendado: 16 GB de RAM (Postgres, Kafka, Redis e Ollama juntos).
- **Datadog:** o GitHub Student Pack dá Datadog Pro grátis para até 10 hosts. Confira a duração e a elegibilidade antes da Etapa 7.
- **AWS:** conta nova ganha créditos (US$ 100 + até US$ 100), mas o plano Free expira em 6 meses ou quando os créditos acabam. Por isso a conta só é criada na Etapa 8. Os vilões de custo são NAT Gateway, MSK, load balancer parado e RDS ligado 24h. Faça destroy depois de cada sessão.
- **Bedrock:** cobra por token. Segure com cache e com um dataset de avaliação pequeno.
- **Segurança do repo:** antes de cada commit, confirme que não há dado da empresa. O CI roda gitleaks e o GitHub bloqueia segredos no push.

---

## 13. Números para o README

| Métrica | Etapa |
|---|---|
| Casos registrados e consultas por semana (uso real) | 2 |
| recall@5 e MRR: full-text vs vetor vs híbrida | 3 |
| Tempo para indexar N casos (síncrono vs Kafka) | 4 |
| Latência da triagem com e sem cache, custo por triagem | 5 |
| Acurácia da stack, hit@5 de arquivos, nota do juiz | 6 |
| SLO cumprido, MTTR do incidente simulado | 7 |
| p95 sob carga (local e AWS) | 9 |
 
---

## 14. ADRs

| # | Decisão | Etapa |
|---|---|---|
| 0001 | Registrar decisões com ADR | 0 |
| 0002 | Monorepo Maven multi-módulo | 0 |
| 0003 | Pacotes por domínio em vez de hexagonal | 1 |
| 0004 | pgvector com SQL próprio vs VectorStore pronto vs banco vetorial dedicado | 3 |
| 0005 | Busca híbrida com RRF | 3 |
| 0006 | Outbox por polling vs Debezium | 4 |
| 0007 | Eventos só com ID vs estado completo | 4 |
| 0008 | Triagem síncrona + assíncrona | 5 |
| 0009 | Ollama e Bedrock atrás da mesma porta | 5 |
| 0010 | Kafka na AWS: MSK vs self-hosted | 8 |
| 0011 | Rede AWS sem NAT Gateway | 8 |
 
---

## Apêndice A — Formato do caso (.md)

````markdown
---
id: CASE-2026-0001
system: billing
module: invoice-export
stack: [java, oracle]
tags: [nullpointer, batch]
resolved_at: 2026-12-10
---
 
# Exportação de notas falha quando o cliente não tem endereço
 
## Sintoma
O que o usuário viu, mensagem de erro, quando acontece.
 
## Causa raiz
Por que acontecia.
 
## Solução
O que foi feito.
 
## Arquivos alterados
- src/main/java/.../InvoiceExporter.java
 
## Queries
```sql
SELECT ...
```
 
## Lições
O que vale lembrar da próxima vez.
````

O parser aceita os títulos em português ou inglês (`Symptom`, `Root cause`, `Solution`, `Changed files`, `Queries`, `Lessons`).
 