# Modo trabalho

Roda só na sua máquina, com os dados em `~/.casebase` (fora do repositório).

> Antes de usar no trabalho, confirme que rodar Docker na máquina da empresa é permitido. O que o MCP devolve vai para o Claude, igual ao que você já cola hoje: vale a mesma política.

## Subir

```bash
cp infra/docker/.env.work.example infra/docker/.env.work   # preencha os valores obrigatórios
docker compose -f infra/docker/compose.work.yaml --env-file infra/docker/.env.work up -d --build --wait
```

`CASEBASE_REDACTION_TERMS` é obrigatório neste modo: liste nome da empresa, clientes e sistemas internos.

O painel fica em http://localhost:8098: importa `.md`, cadastra repositórios, cria chaves e mostra o que falta indexar.

Para dividir o servidor com outras pessoas, veja o [modo time](team-mode.md).

## Conectar o Claude Code

```bash
claude mcp add --transport http casebase http://127.0.0.1:8090/mcp --header "X-API-Key: <CASEBASE_API_KEY>"
claude mcp add --transport http casebase-triage http://127.0.0.1:8092/mcp --header "X-API-Key: <CASEBASE_API_KEY>"
```

No modo demo as portas são `8080` e `8082`.

## Fechar um chamado

A skill versionada em `.claude/skills/fechar-chamado` gera o `.md` no [formato de caso](case-format.md) e chama `register_case`. Para usar em outros projetos:

```bash
cp -R .claude/skills/fechar-chamado ~/.claude/skills/
```

## Diário de uso

Copie [usage-diary.md](usage-diary.md) para `~/.casebase/usage-diary.md` e preencha lá. O arquivo do repositório é só o modelo: o preenchido nunca vai para o Git.
