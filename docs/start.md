# Começar

Um banco com os chamados resolvidos, usado de dentro do Claude Code. São três partes: o servidor, os seus `.md` e o comando `/chamado`.

> Antes de usar no trabalho, confirme com a empresa. O que a busca devolve e o que você cola no chamado vão para a sua conta do Claude.

## 1. Subir

Precisa de Git e Docker. No Windows, use o WSL ou o Git Bash.

```bash
git clone https://github.com/hugaojanuario/casebase.git && cd casebase
cp infra/docker/.env.work.example infra/docker/.env.work
```

Em `infra/docker/.env.work`, preencha:

- `CASEBASE_API_KEY` e `DB_PASSWORD`: gere cada um com `openssl rand -hex 24`;
- `CASEBASE_REDACTION_TERMS`: nomes da empresa, clientes e sistemas que devem ser mascarados. O termo é trocado também no meio das palavras, então evite siglas curtas;
- Docker com menos de 6 GB: `EMBEDDING_PROVIDER=none` e `JAVA_TOOL_OPTIONS=-Xmx256m`. A busca passa a usar só as palavras.

```bash
docker compose -f infra/docker/compose.work.yaml --env-file infra/docker/.env.work up -d --build
```

O painel abre em http://localhost:8098. Entre com a `CASEBASE_API_KEY`.

## 2. Importar os casos

Em **Importar**, *Casos resolvidos*, envie os seus `.md`. O formato completo da skill `/fechar-chamado` é reconhecido, e outros `.md` também entram: veja o [formato de caso](case-format.md). Importar de novo atualiza, sem duplicar.

Depois confira dois ou três na busca. Sem os casos, o `/chamado` é só o Claude de sempre.

## 3. Conectar o Claude Code

Em **Acesso**, crie a sua chave e rode no terminal o comando que aparece. Depois instale as skills:

```bash
mkdir -p ~/.claude/skills && cp -R .claude/skills/* ~/.claude/skills/
```

Abra uma sessão nova e aponte a pasta dos seus projetos, uma vez só:

```
/conectar-repos ~/projetos
```

## 4. Usar

```
/chamado 12345 <texto do chamado>
```

Cole os prints na mensagem ou passe o caminho dos arquivos: imagens, PDF e textos. O Claude:

1. lê tudo e busca casos parecidos;
2. confirma a causa no seu código local;
3. mostra causa, evidências e correção;
4. pergunta se é para **corrigir agora**, em uma branch nova, ou **só mapear**;
5. salva o caso sozinho, com o número do chamado e o status.

Os anexos não vão para o servidor, só o registro escrito. Quando validar a correção, diga que funcionou: o caso passa para *Resolvido*. Se o chamado voltar, use o mesmo número e ele parte do que já foi feito.

## Depois, se precisar

| Para | Veja |
|---|---|
| Dividir o servidor com o time | [Modo time](team-mode.md) |
| Busca no código de repositórios que você não clonou | [Modo time](team-mode.md#2-alimentar), *Repositórios* |
| Triagem pelo painel e webhook do GitHub | suba com `--profile triage` e preencha `TRIAGE_DB_PASSWORD` |
