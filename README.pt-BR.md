# casebase

[Read in English](README.md)

> Memória de sustentação com IA. Cada chamado resolvido vira contexto para o seu assistente no próximo.

## O problema

Na sustentação, cada dia passa por sistemas em Java, Angular, PHP, Oracle e SQL Server. O contexto para resolver um chamado (como o módulo funciona, o que já quebrou, que query resolve) está espalhado ou só na cabeça de alguém, e precisa ser explicado de novo ao assistente de IA a cada chamado.

## O que o casebase faz

- **Base de conhecimento:** sistemas, módulos, chamados resolvidos (casos), schemas de tabelas e queries salvas.
- **Servidor MCP:** o Claude Code consulta a base sozinho: casos parecidos, contexto do módulo, schemas.
- **Documentação e código:** importa Markdown em qualquer formato e lê os repositórios do time a cada hora, para saber qual arquivo faz o quê.
- **Seu assistente é o motor:** cada dev conecta o próprio Claude Code com uma chave pessoal. O servidor entrega as evidências, sem precisar de modelo pago.
- **Painel:** importação, repositórios, módulos, chaves de acesso e status no navegador.
- **Triagem com IA:** para um chamado novo, sugere a stack, casos parecidos, arquivos suspeitos e a causa provável.
- **Avaliação:** números medidos de quanto a busca e a triagem acertam.

## Arquitetura

```mermaid
flowchart LR
    CC[Claude Code] -- MCP --> API[knowledge-api]
    CC -- MCP --> TR[triage-service]
    UI[UI Angular] --> API & TR
    GH[Webhook do GitHub] --> TR
    API -- outbox --> K[(Kafka)]
    K --> WK[knowledge-worker]
    K <--> TR
    TR -- busca --> API
    API & WK & TR --> PG[(PostgreSQL + pgvector)]
    API & TR --> R[(Redis)]
    API & WK & TR --> AI[Ollama / Amazon Bedrock]
```

- O caso é salvo junto com o evento (outbox): nada se perde se o Kafka cair. O worker gera os vetores no próprio ritmo, ignora eventos repetidos e manda para a DLQ o que continua falhando.
- A busca junta vetores com termos exatos (identificadores, códigos de erro) por Reciprocal Rank Fusion.
- A triagem responde mesmo com o modelo de linguagem fora do ar: devolve casos e arquivos, marcada como degradada.

Java 21 · Spring Boot 4.2 · Spring AI 2.1 (MCP) · PostgreSQL + pgvector · Apache Kafka · Redis · Resilience4j · Ollama / Amazon Bedrock · Angular · Testcontainers · Terraform · AWS (ECS Fargate, RDS, S3) · Datadog · GitHub Actions · k6

## Usar no dia a dia

```
/chamado 12345 <texto do chamado, prints e documentos>
```

O Claude Code busca casos parecidos, encontra a causa no seu código, pergunta se corrige ou só mapeia, e salva o caso. O passo a passo está em [Começar](docs/start.md).

## Rodar a demo completa

Requisitos: Docker com cerca de 8 GB de memória, `curl` e `jq`. A primeira subida baixa uns 3 GB de modelos.

```bash
git clone https://github.com/hugaojanuario/casebase.git && cd casebase
docker compose -f infra/docker/compose.yaml --profile apps up -d --build
hacks/smoke-test.sh      # registra um caso, espera o índice, busca e tria um chamado
```

Toda mudança no ambiente roda esse mesmo comando do zero no [CI](.github/workflows/demo.yml).

**Pouca memória?** Se o Docker tem menos de 8 GB, os modelos não cabem e os casos ficam sem indexar. Crie `infra/docker/.env` com `EMBEDDING_PROVIDER=none`, `CHAT_PROVIDER=none` e `JAVA_TOOL_OPTIONS=-Xmx256m`: a busca usa só as palavras, e o diagnóstico fica com o Claude Code. Em um Mac, o Ollama nativo gasta menos: use `OLLAMA_URL=http://host.docker.internal:11434`.

| | |
|---|---|
| UI | http://localhost:8088 (chave de API `change-me`) |
| API de conhecimento e MCP | http://localhost:8080/swagger-ui.html |
| API de triagem e MCP | http://localhost:8082/swagger-ui.html |
| Kafka UI | http://localhost:8085 |

Conectar o Claude Code:

```bash
claude mcp add --transport http casebase http://127.0.0.1:8080/mcp --header "X-API-Key: change-me"
claude mcp add --transport http casebase-triage http://127.0.0.1:8082/mcp --header "X-API-Key: change-me"
```

`./mvnw verify` compila e testa tudo (Java 21 e Docker). Para carregar issues públicas, veja [eval/README.md](eval/README.md). Para usar no trabalho, com dados só na sua máquina, veja o [modo trabalho](docs/work-mode.md).

## Números medidos

Dados públicos: 1.878 issues resolvidas do Keycloak (Java), NG-ZORRO (Angular), Open Source Point of Sale e GLPI (PHP). Relatórios em [eval/reports](eval/reports).

**Busca**, 40 perguntas, metade em português, sobre issues em inglês:

| | recall@5 | caso certo em 1º | MRR@10 | p50 |
|---|---|---|---|---|
| Full-text | 0,425 | 0,200 | 0,286 | 110 ms |
| Vetor (bge-m3) | 0,975 | 0,775 | 0,867 | 620 ms |
| Híbrida | 0,975 | 0,775 | 0,867 | 478 ms |

A primeira versão híbrida comparava todas as palavras e era *pior* que só vetores (MRR 0,551). Agora o lado de texto só olha termos exatos: aqui, empata com os vetores.

**Arquivos suspeitos**, 60 issues abertas depois que a base foi fechada, sem modelo de linguagem:

| | um arquivo alterado no top 5 | p50 da triagem |
|---|---|---|
| Só arquivos de casos parecidos | 16,7% | 788 ms |
| Com o mapa de código | 23,3% | 3.140 ms |
| Com o mapa de código, query corrigida | 26,7% | 765 ms |

O `EXPLAIN ANALYZE` mostrou o PostgreSQL interpretando o chamado de novo para cada um dos 11.336 arquivos. Um `materialized` e uma função de ranking mais barata deixaram a triagem quatro vezes mais rápida.

**Triagem com modelos locais pequenos**, as mesmas 60 issues, num runner do GitHub Actions sem GPU:

| | um arquivo alterado no top 5 | causa provável, 1 a 5 | p50 |
|---|---|---|---|
| Só busca | 26,7% | - | 2,9 s |
| qwen2.5:3b, prompt v1 | 30,0% | 2,8 | 26,7 s |
| qwen2.5:3b, prompt v2 | 26,7% | 2,5 | 42,4 s |
| llama3.2:3b, prompt v2 | 33,3% | sem nota, ele é o juiz | 25,0 s |

A stack foi acertada em 98,3% dos chamados, sempre decidida pela busca. Modelos desse tamanho somam pouco: o melhor achou 4 issues a mais que a busca sozinha, pouco para afirmar que é melhor. O segundo prompt não ajudou, então o `triage-v1` continua o padrão. Hoje o valor está na busca e nos casos parecidos, não no diagnóstico escrito.

**Indexação**: na versão síncrona, quem chamava esperava os vetores, a 1,3 caso por segundo. Com Kafka, a API aceitou os 1.878 casos em 14 s, e o worker terminou em 16 minutos de tempo ativo, sem nada na DLQ.

**Carga**, 5 usuários simultâneos num runner do GitHub Actions sem GPU, 300 casos ([detalhes](load-tests/README.md)):

| | p50 | p95 | p99 | requisições/s |
|---|---|---|---|---|
| Busca híbrida, sem cache | 305 ms | 376 ms | 429 ms | 15,7 |
| Busca híbrida, com cache | 91 ms | 138 ms | 304 ms | 50,3 |
| Tool MCP de busca, com cache | 88 ms | 133 ms | 153 ms | 53,9 |

As 40 perguntas se repetem, então as linhas com cache são o melhor caso. A meta de 99% abaixo de 300 ms ainda não é cumprida: faltam 4 ms com cache.

Salvo indicação, medido num MacBook de 8 GB, na bateria e dividido com outros trabalhos. Leia os tempos como ordem de grandeza.

## Limitações conhecidas

- As perguntas da busca foram escritas por um assistente de IA no papel de analista de suporte, não tiradas de chamados reais.
- O mapa de código vem da versão atual de cada repositório, então pode já conter arquivos criados pelas correções em teste.
- O modelo que dá nota à causa provável é pequeno e ainda não foi validado contra notas humanas. O [passo a passo](eval/README.md) está pronto.
- O código do [Datadog](infra/datadog) e da [AWS](docs/aws.md) passa no `terraform validate`, mas nunca foi aplicado numa conta real.
- Cada pessoa tem uma chave, mas todos leem tudo: não há permissão por sistema ou repositório.
- O diagnóstico feito por um Claude Code conectado ainda não foi medido. Os números acima são da busca e dos modelos pequenos do servidor.
- A redação usa padrões e uma lista de termos. Reduz o risco, mas não dispensa revisar o que você registra.

## Privacidade

Este repositório é público e **não contém dado de empresa**. A demo usa só issues e PRs de projetos open source e schemas públicos de exemplo. No trabalho, tudo roda local, com configuração separada, dados fora do repositório, modelo local e redação automática (e-mail, CPF/CNPJ, IP, credenciais).

## Mais

[Começar](docs/start.md) · [Arquitetura e roadmap](docs/ARCHITECTURE.md) · [Decisões (ADRs, em inglês)](docs/adr) · [Modo trabalho](docs/work-mode.md) · [Modo time](docs/team-mode.md) · [Formato do caso](docs/case-format.md) · [Webhook do GitHub](docs/github-webhook.md) · [Runbooks](docs/runbooks/README.md)

Licença [MIT](LICENSE).
