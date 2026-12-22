# 9. Ollama and Bedrock behind the same interface

- **Status:** Accepted
- **Date:** 2026-12-22

## Context

Work data must stay on the machine, which requires a local model. The public demo runs on AWS, where a managed model is simpler than a GPU. The code must not care which one answers.

## Decision

Services depend on two small interfaces: `EmbeddingClient` in Knowledge and `LlmClient` in Triage. Spring AI implements both, with Ollama by default and Amazon Bedrock in the `bedrock` profile.

`LlmClient` returns a Java record, not text: the model receives the JSON schema and answers in that format. Suspect files are numbers of a list of candidates, so a path that does not exist can never be suggested.

Retry, circuit breaker and cache wrap the interface and work the same for every provider. When the model fails, the triage still returns similar cases and files, marked as `degraded`.

## Alternatives considered

- **Spring AI types everywhere:** less code, but prompts, retries and token counting would spread through the domain.
- **Only Bedrock:** better answers, but work tickets would leave the machine.

## Consequences

- **Positive:** changing the model is configuration, and both can be compared by the same evaluation.
- **Negative:** vectors of different models are not comparable, so changing the embedding model requires `POST /admin/reindex`.
