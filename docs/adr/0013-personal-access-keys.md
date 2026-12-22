# 13. Personal access keys

- **Status:** Accepted
- **Date:** 2026-12-22

## Context

A team shares one server. With a single key, access cannot be taken from one person, and nobody knows who registered a case. Claude Code sends a fixed header, so a key per person is enough.

## Decision

`CASEBASE_API_KEY` identifies the administrator, who creates and revokes one key per person. Only the SHA-256 hash is stored: the keys are random, so a slow hash would add nothing. Personal keys read and register knowledge, but do not manage keys, repositories, deletions or reindexing.

Knowledge owns the keys. Triage asks it who owns each one and remembers the answer for one minute.

## Alternatives considered

- **OAuth on the MCP server:** the right step for many teams or a company login, but it needs an identity provider.
- **Keys in an environment variable:** no table, but each change would need a restart.

## Consequences

- **Positive:** access is revoked in one click, and each case tells who wrote its current version.
- **Negative:** a revoked key may work in the triage service for up to one minute. There are only two levels, without permission by system or repository: everyone reads everything.
