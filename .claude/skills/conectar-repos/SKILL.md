---
name: conectar-repos
description: Aponta onde estão os clones locais dos repositórios, para o casebase abrir e corrigir o código no computador do dev. Use quando pedirem para conectar, apontar ou mapear repositórios ou projetos locais, ou com /conectar-repos <pasta>.
---

# Conectar repositórios locais

O servidor do casebase diz em qual repositório está o problema. Esta skill diz em qual pasta deste computador ele está. A lista fica só aqui, em `~/.config/casebase/repos.tsv`.

## Passos

1. Se ninguém indicou uma pasta, pergunte onde ficam os projetos. Não procure no computador inteiro.
2. Rode `bash <pasta desta skill>/scan.sh <pasta>...`. Ele procura até 5 níveis abaixo e só lê os endereços do `git remote`.
3. Mostre os repositórios encontrados, com a pasta. Se um repositório tiver mais de um clone, pergunte qual usar e apague do arquivo as linhas dos outros.

Rode de novo ao clonar algo novo ou mover uma pasta. A nova leitura substitui só as linhas da pasta indicada.

## Como usar a lista

Cada linha tem repositório, pasta e host, separados por tab. O repositório é o mesmo nome que o casebase devolve, como `dono/nome`. Compare sem diferenciar maiúsculas.

- **Está na lista:** leia e corrija nessa pasta.
- **Não está:** pergunte antes de clonar e em qual pasta. Use o Git da pessoa e depois rode o `scan.sh` nessa pasta.
- **Antes de alterar:** veja `git status`. Não mexa em trabalho não commitado. Corrija em uma branch nova, e só faça commit ou push se a pessoa pedir.
