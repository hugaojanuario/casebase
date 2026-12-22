# Daily cost of language models

**Impact:** money. Local models cost zero, so this alert only fires with Bedrock.

## Confirm

1. *AI* dashboard: did the number of triages grow, or the tokens of each one?
2. Find the source: `GET /tickets/{id}` shows `API`, `MCP` or `GITHUB`. `GITHUB` means a batch.

## Common causes

| Sign | Cause | Fix |
|---|---|---|
| Many tickets from `GITHUB` | import with a large `--max` | stop the batch: `$DC stop triage-service`; it continues later from the same point |
| Cache hit rate at zero | Redis down | restart Redis; the answers are cached again |
| More tokens per triage | new prompt version | go back with `PROMPT_VERSION` |
| Evaluation running | expected | tell the team, raise `daily_llm_budget_usd` for the day |

**Relief:** `CHAT_PROVIDER=none` stops the cost at once and keeps search working.

## Over when

The cost per hour returns to the usual value.
