---
name: fechar-chamado
description: Gera o .md do chamado resolvido na sessão, no formato de caso do casebase, e registra com a tool register_case. Use ao finalizar chamado, ticket ou bug, ou com /fechar-chamado.
---

# Fechar chamado

Transforme a sessão atual em um caso que outro Claude consiga achar e entender sem nenhum outro contexto.

## Regras

- Não invente. O que não apareceu na sessão fica de fora, ou como "Não identificado" se a seção for obrigatória.
- Mascare senhas, tokens, connection strings e dados pessoais. O casebase redige de novo ao salvar, mas não conte só com isso.
- Se o número do chamado não estiver na sessão, pergunte. Só essa pergunta.

## Passos

1. Leia a conversa inteira. Nos repositórios usados, confirme as mudanças só com leitura: `git status --short`, `git log --oneline -15`, `git diff --stat`.
2. Escreva o caso no formato abaixo e mostre em um bloco de código com 4 crases.
3. Pergunte: "Registro no casebase?"
4. Com a confirmação, chame `register_case` com o Markdown completo e mostre o id devolvido. Se a tool não estiver disponível, diga isso e pare.

## Formato

````markdown
---
id: <número do chamado>
system: <sistema>
module: <módulo>
stack: [java, angular, php, oracle, sqlserver, postgres]
tags: [<termos que alguém buscaria>]
resolved_at: <aaaa-mm-dd>
---

# <problema em uma frase, com o erro principal>

## Sintoma
O que o usuário viu, mensagem de erro exata, quando acontece, quem é afetado.

## Causa raiz
Explicação técnica. Se não foi confirmada, diga.

## Solução
O que foi feito e por quê, alternativas descartadas, deploy e como foi validado.

## Arquivos alterados
- caminho/completo/do/Arquivo.java

## Queries
Para que serve cada uma:
```sql
SELECT ...
```

## Lições
O que já foi descartado, onde olhar primeiro se voltar, pendências e riscos.
````

`stack` leva só o que o chamado usou. Os nomes das seções não podem mudar: seção com outro nome não entra na busca.
