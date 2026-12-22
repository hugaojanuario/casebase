# 14. The server reads the repositories, but does not keep the clone

- **Status:** Accepted
- **Date:** 2026-12-22

## Context

The code map tells the assistant where to look, and it must follow the repositories without anyone running a tool. The API and the worker are separate processes, on AWS without a shared disk.

## Decision

The administrator registers the HTTPS address. The worker compares the last commit every hour and, when it changed, makes a shallow bare clone in a temporary folder, reads it and deletes it. Names and doc comments go to the code map, Markdown files become documents, and the masked source goes to `code_contents`.

- **No working tree:** symbolic links and file names of the repository never touch the disk of the server.
- **Allowed hosts:** only HTTPS to listed hosts, so the server cannot be used to reach its internal network.
- **Token:** one read-only token, in the environment, sent only to `GIT_HOST`. Repositories of github.com use a GitHub App instead, see [ADR 0015](0015-github-app-for-private-repositories.md).

## Alternatives considered

- **Permanent clones in a volume:** faster updates, but a shared disk between the services and state to repair.
- **Embedding the whole source:** finds more, but multiplies the chunks. On a CPU the vectors are already the slowest step.

## Consequences

- **Positive:** the database is the only state, and unchanged files keep their vectors.
- **Negative:** each update downloads the whole last commit, and there is one token for all private repositories. The masked source can differ from the original, so a local copy is always preferred.
