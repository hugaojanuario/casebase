# Triage is slow

**Impact:** whoever called `triage_ticket` waits more than a minute.

## Confirm

1. Open a slow trace of `POST /triages` and compare the spans: search in `knowledge-api` or the call to the model?
2. In the *AI* dashboard, check whether tokens grew together with the time.

## Common causes

| Sign | Cause | Fix |
|---|---|---|
| Model span dominates, tokens as usual | Ollama running on CPU or without memory | `ollama ps` must show the GPU; close other models |
| Model span dominates, more input tokens | tickets with long logs pasted | nothing urgent; the prompt already limits the text |
| First call slow, the next ones fast | model being loaded | raise `keep-alive` in Ollama |
| Search span dominates | see [search-slo.md](search-slo.md) | |

**Relief:** set `CHAT_PROVIDER=none` and restart `triage-service`. Similar cases and files come back in about a second, without probable cause.

## Over when

p95 below 45 seconds for 15 minutes.
