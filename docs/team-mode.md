# Modo time

Um servidor com o conhecimento de todos, e cada dev usando o próprio Claude Code como motor.

```mermaid
flowchart LR
    A[Claude Code da Ana] & B[Claude Code do Beto] -- MCP + chave pessoal --> S[casebase no servidor]
    P[Painel web] --> S
    S --> DB[(casos, documentos e mapa de código)]
    G[Repositórios Git] -- a cada hora --> S
```

O servidor busca, e o Claude de cada um raciocina e corrige, no clone local do dev. O servidor só lê os repositórios, nunca altera. Por isso não é preciso contratar um modelo de chat: o servidor só usa o `bge-m3` da busca, que é local.

> **Antes de começar:** o que a busca devolve vai para a conta Claude de quem perguntou. Confirme com a empresa se isso é permitido e em qual tipo de conta.

## 1. Subir

Siga o [modo trabalho](work-mode.md) na máquina que será o servidor. Em `.env.work`:

- `CASEBASE_REDACTION_TERMS`: nomes da empresa, clientes e sistemas que devem ser mascarados;
- `CASEBASE_SECRET_KEY`: opcional, protege a chave do GitHub guardada no banco. Sem ela, vale a `CASEBASE_API_KEY`;
- `GIT_HOST` e `GIT_TOKEN`: só para repositórios privados **fora do github.com**, com um token **só de leitura**.

As portas só escutam em `127.0.0.1`. Para o time acessar, ponha um proxy com HTTPS (Caddy, nginx) na frente da porta `8098`, de preferência só na VPN. Essa porta serve o painel, as APIs e o MCP. Sem HTTPS, as chaves passam abertas na rede.

A triagem no painel e o webhook do GitHub são opcionais: suba com `--profile triage` e preencha `TRIAGE_DB_PASSWORD`. Sem modelo de chat (`CHAT_PROVIDER=none`, o padrão), eles mostram só casos e arquivos.

## 2. Alimentar

No painel, com a chave `CASEBASE_API_KEY` (ele segue o idioma do navegador; para trocar, clique na sua foto e abra **Configurações**, *Idioma*):

| O que você tem | Onde entra | Resultado |
|---|---|---|
| `.md` de chamados antigos | **Importar**, *Casos resolvidos* | casos na busca |
| `.md` que explicam sistemas, regras e procedimentos | **Importar**, *Documentação* | documentos na busca |
| Código | **Repositórios**, com o endereço HTTPS | mapa de código, atualizado a cada hora. Os `.md` do repositório viram documentos |
| O que cada módulo faz | **Módulos** | contexto lido antes de mexer no módulo |

- **Repositórios privados do GitHub:** em **Repositórios**, clique em **Conectar GitHub**.
  1. O GitHub abre com o app preenchido. Confirme a criação.
  2. Escolha a conta ou a organização e os repositórios. Se você não for dono da organização, o pedido vai para os donos.
  3. De volta ao painel, adicione os repositórios da lista.
- **Formato:** qualquer `.md` entra. Títulos como *Problema*, *Causa*, *Solução* e *Arquivos alterados* são reconhecidos, e o que não for reconhecido vai para as lições. Veja o [formato de caso](case-format.md).
- **Arquivos muito bagunçados:** use a skill `/importar-casos <pasta>` no Claude Code. Ele lê, converte e registra.
- **Importar de novo** a mesma pasta atualiza os casos, sem duplicar. A referência é o caminho do arquivo, então não renomeie as pastas.
- **Primeira carga:** tudo é encontrado pelas palavras em poucos instantes. A busca por significado chega depois, conforme os vetores ficam prontos. Sem GPU isso pode levar horas em repositórios grandes, e o **Status** mostra quanto falta.
- **Sempre revise** o que contém dado sensível. A redação automática reduz o risco, mas não o elimina.

## 3. Conectar cada dev

Em **Acesso**, crie uma chave com o nome da pessoa e envie os comandos que aparecem. Já vêm preenchidos, um para cada serviço no ar. A chave só aparece uma vez.

Para conferir, `claude mcp list` deve mostrar `casebase` conectado, e também `casebase-triage` se a triagem estiver ligada.

Depois, cada dev instala as skills, a partir de um clone do casebase:

```bash
mkdir -p ~/.claude/skills && cp -R .claude/skills/* ~/.claude/skills/
```

E aponta, no Claude Code, a pasta onde ficam os seus projetos:

```
/conectar-repos ~/projetos
```

A skill reconhece cada clone pelo `git remote` e guarda a lista em `~/.config/casebase/repos.tsv`, só nesse computador. Com ela, o Claude abre o projeto certo mesmo quando o problema está em outro repositório. Rode de novo ao clonar algo novo. No Windows, use o Git Bash ou o WSL.

## 4. Usar

No Claude Code, dentro do projeto:

- `/chamado <número> <texto e anexos>`: investiga, corrige se você quiser e salva o caso sozinho;
- ou cole o chamado e peça para investigar: ele chama `get_ticket_context`, abre os arquivos suspeitos no seu clone e confirma a causa. Se você concordar, corrige em uma branch nova;
- ou use o prompt pronto `/mcp__casebase__solve_ticket`;
- se não usou `/chamado`, registre o caso no fim com `/fechar-chamado`.

## 5. Manter documentado

| Quando | O que fazer |
|---|---|
| Resolveu um chamado | nada, o `/chamado` já salva. Diga quando a correção for validada |
| Entendeu como algo funciona | peça "registre isso como documento": o Claude usa `register_document` |
| Mudou uma regra que vive com o código | edite o `.md` do repositório: o servidor lê sozinho |
| Alguém saiu do time | **Acesso**, *Revogar* |

## Limites

- Todos leem tudo: não há permissão por sistema ou repositório.
- Só os nomes de classes, métodos, tabelas e comentários de documentação entram na busca de código, não o corpo inteiro.
- Linguagens do mapa: Java, TypeScript, JavaScript, PHP e SQL.
- Há um token de Git por servidor.
