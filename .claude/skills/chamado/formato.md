# Formato do registro

O casebase reconhece este formato pelo título, pela tabela e pelos nomes das seções. Não mude esses nomes.

- Não invente. O que não apareceu na sessão fica como `Não identificado na sessão`, e o que não cabe no caso, como `Não se aplica`.
- Mascare com `***` senhas, tokens, connection strings e dados pessoais, também os que aparecem nos anexos.
- Nas queries, diga antes do bloco para que serve e, depois dele, `Resultado:` com o que voltou. Não copie dados de clientes.
- Escreva para um Claude que não tem nenhum outro contexto.

`````markdown
# Chamado <número> — <título curto>

| Campo | Valor |
|---|---|
| Chamado | |
| GMUD | |
| Data | |
| Status final | Resolvido / Paliativo / Pendente / Aguardando deploy |
| Sistema / módulo | |
| Ambiente(s) | |
| Solicitante / área | |
| Branch / PR / commits | |

## 1. Resumo
3 a 5 linhas: problema, causa, solução, status.

## 2. Problema relatado
Sintoma, mensagem de erro exata, como reproduzir, quem é afetado, desde quando.

## 3. Contexto técnico
- Projetos/repositórios usados (nome, caminho, branch, stack/linguagem)
- Bancos, schemas e tabelas envolvidos
- Serviços, endpoints, jobs, filas, integrações
- Arquivos-chave para entender o fluxo (caminho + papel de cada um)

## 4. Linha de raciocínio / investigação
Em ordem cronológica. Para cada passo: hipótese → o que foi verificado (arquivo, query, log) → resultado → conclusão.
Incluir os caminhos descartados e por quê.

## 5. Causa raiz
Explicação técnica clara. Se não foi confirmada, dizer isso.

## 6. Decisões tomadas
Para cada uma: decisão, motivo, alternativas consideradas e por que foram descartadas.

## 7. Queries e comandos
### Que funcionaram
Cada um com: para que serve, o bloco completo e literal (```sql / ```bash), e o resultado obtido.
### Que não funcionaram / foram descartados
Curto: o que era e por que não serviu.

## 8. Alterações realizadas
Por arquivo: caminho completo, o que mudou, por quê. Trechos-chave antes/depois quando relevante.
Incluir também: scripts de banco (DML/DDL), dados corrigidos, configurações, variáveis de ambiente (sem valores sensíveis).

## 9. Deploy / GMUD
Número da GMUD, data, ambiente, branch/commit/PR, passos executados, plano de rollback.

## 10. Validação
Como foi testado, evidências, o que ainda não foi validado.

## 11. Pendências, riscos e pontos de atenção
O que ficou em aberto, débitos técnicos, efeitos colaterais possíveis, quem precisa ser avisado.

## 12. Se o chamado voltar
Checklist objetivo: onde olhar primeiro, queries de diagnóstico prontas, hipóteses mais prováveis.

## 13. Glossário
Siglas, termos internos e nomes de sistemas citados na sessão (se houver).

## 14. Instruções para o Claude que ler este arquivo
Como usar este documento para retomar o caso: quais repositórios clonar/abrir, quais arquivos ler primeiro, o que já foi descartado (não repetir), e qual o estado atual.
`````
