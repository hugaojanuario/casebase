# 1. Record architecture decisions

- **Status:** Accepted
- **Date:** 2026-12-20

## Context

casebase will go through several technical choices: database, messaging, AI providers, cloud and observability. Without a record, the reasons behind each choice get lost. Months later nobody remembers why something was done, and decisions get revisited or reverted without knowing their trade-offs.

This is also a portfolio project, so the reasoning matters as much as the code.

## Decision

Every significant architecture decision is recorded as an ADR in `docs/adr/`:

- One Markdown file per decision, numbered in sequence: `NNNN-short-title.md`.
- Each ADR follows `0000-template.md`: context, decision, alternatives and consequences.
- A decision is significant when it is hard to reverse, affects more than one module, or picks between real alternatives.
- Accepted ADRs are not edited. When a decision changes, a new ADR is written and the old one is marked `Superseded by ADR-NNNN`.

## Alternatives considered

- **No formal record:** zero effort, but the reasoning disappears.
- **Code comments or PR descriptions:** scattered and hard to find later.
- **A wiki outside the repository:** drifts out of sync with the code.

## Consequences

- **Positive:** the "why" of the architecture lives next to the code and is versioned with it.
- **Positive:** writing the alternatives down forces a real comparison before committing to one.
- **Negative:** a small extra effort for each significant decision.
