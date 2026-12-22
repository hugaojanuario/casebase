# 12. The developer's own assistant does the diagnosis

- **Status:** Accepted
- **Date:** 2026-12-22

## Context

The triage service asks its own model for the probable cause. The local models that fit a small server add little: the best one found a changed file for 33% of the issues, against 27% with search alone. Better models cost money for each ticket. The developers of the team already have Claude Code, a much stronger model with the code open next to it.

## Decision

The server offers knowledge, and the assistant connected through MCP reasons with the account of its own developer. `get_ticket_context` returns the stack, similar cases in full and suspect files without calling any language model. `search_code`, `read_code_file` and `search_documents` cover what the ticket alone does not reach.

`triage_ticket` and the model of the server remain for work without a person: the GitHub webhook and batches. `CHAT_PROVIDER=none` turns that model off.

## Alternatives considered

- **Only the model of the server:** one place to configure, but weaker or paid per ticket.
- **The login of one developer on the server:** a personal subscription is not a service account. Automatic work should use an API key or Bedrock.

## Consequences

- **Positive:** no cost for a chat model, and the quality follows the assistant of each developer. The server only needs the embedding model.
- **Negative:** what the search returns goes to the provider of the assistant, so the company must allow it.
- **Not measured yet:** the evaluation covers the models of the server, not the diagnosis made by Claude Code.
