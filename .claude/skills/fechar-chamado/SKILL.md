---
name: fechar-chamado
description: Gera o registro completo do chamado resolvido na sessão e salva no casebase com a tool register_case. Use ao finalizar chamado, ticket ou bug que não começou com /chamado, ou com /fechar-chamado.
---

# Fechar chamado

Para sessões que não começaram com `/chamado`, que já salva sozinho.

1. Leia a conversa inteira. Nos repositórios usados, confirme as mudanças só com leitura: `git branch --show-current`, `git status --short`, `git log --oneline -15`, `git diff --stat`.
2. Se o número do chamado não estiver na sessão, pergunte. Só essa pergunta.
3. Escreva o registro no formato de `../chamado/formato.md`, com todas as regras de lá, e mostre em um bloco de código com 5 crases.
4. Pergunte: "Salvo no casebase?"
5. Com a confirmação, chame `register_case` com o Markdown completo e mostre o id devolvido. Se a tool não estiver disponível, diga isso e pare.
