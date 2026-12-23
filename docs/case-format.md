# Case format

A case is a Markdown file with YAML front matter. Import it with `POST /cases/import` or with the MCP tool `register_case`. Notes that do not follow it can be imported too: see [Ticket report](#ticket-report) and [Other formats](#other-formats).

````markdown
---
id: CASE-2026-0001
system: billing
module: invoice-export
stack: [java, oracle]
tags: [nullpointer, batch]
resolved_at: 2026-12-10
---

# Invoice export fails when the customer has no address

## Symptom
What the user saw, the error message and when it happens.

## Root cause
Why it happened.

## Solution
What was done.

## Changed files
- src/main/java/com/example/InvoiceExporter.java

## Queries
Customers without an address:
```sql
SELECT id FROM customers WHERE address_id IS NULL
```

## Lessons
What is worth remembering next time.
````

## Front matter

| Field | Required | Notes |
|---|---|---|
| `id` | no | External reference: letters, digits and `. / # - _`. Importing the same `id` again updates the case. |
| `system` | no | Created when it does not exist. |
| `module` | no | Defaults to `general` when only `system` is given. |
| `stack` | no | `java`, `angular`, `php`, `oracle`, `sqlserver`, `postgres`, `javascript`. Anything else becomes `OTHER`. |
| `tags` | no | Free text. |
| `resolved_at` | no | `yyyy-MM-dd`. |

## Sections

| English | Portuguese | Required |
|---|---|---|
| `# Title` | `# Título` | yes |
| `Symptom` | `Sintoma` | yes |
| `Root cause` | `Causa raiz` | no |
| `Solution` | `Solução` | yes |
| `Changed files` | `Arquivos alterados` | no |
| `Queries` | `Queries`, `Consultas` | no |
| `Lessons` | `Lições` | no |

- Headings ignore case and accents. Sections with other names are not indexed, but stay in the stored file.
- Text before a SQL block is its description. The dialect comes from the block language (```` ```oracle ````, ```` ```tsql ````) or, for plain `sql`, from the only database in `stack`.
- Everything is redacted before it is saved, including the stored file.

## Ticket report

The complete record written by the `/chamado` and `/fechar-chamado` skills: `# Chamado <number> — <title>`, a table of fields and numbered sections in Portuguese. The template is in [formato.md](../.claude/skills/chamado/formato.md). It works in every import and in `register_case`.

| Report | Case |
|---|---|
| Number in the title, or *Chamado* in the table | `id` |
| *GMUD*, and *Status final* when it is not solved | tags. An open status also starts the solution |
| *Data*, *Sistema / módulo* | `resolved_at`, `system` and `module` |
| *Problema relatado*, *Resumo* | symptom |
| *Causa raiz* | root cause |
| *Alterações realizadas*, *Decisões*, *Deploy*, *Validação* | solution, and the changed files |
| *Queries e comandos* | only the SQL that worked becomes queries |
| The rest, with what was discarded | lessons |

*Problema relatado* and *Causa raiz* are required. Sections with *Não se aplica* or *Não identificado na sessão* are left out.

## Other formats

`POST /cases/import-notes` and the Import page of the UI accept any Markdown or text file. When the format above does not match, the file is read this way:

- **Title:** the first `# heading`, or else the file name.
- **Sections:** by words in the heading, in Portuguese or English, also when the heading is only a bold line. *Problema*, *Erro* and *Descrição* are the symptom. *Causa* and *Análise* are the root cause. *Correção*, *Ajuste* and *O que foi feito* are the solution.
- **Text before the first known heading** goes to the symptom, and unknown sections go to the lessons. Without a solution, the whole text becomes the solution.
- **Stack:** from the front matter, or else from names in the text, such as PHP or `ORA-01400`.
- **Reference:** the `id` of the front matter, or else the path of the file. The same path updates the case.
