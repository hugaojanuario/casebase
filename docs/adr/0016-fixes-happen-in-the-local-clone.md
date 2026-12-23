# 16. Fixes happen in the local clone of each developer

- **Status:** Accepted
- **Date:** 2026-12-23

## Context

The server reads the repositories ([ADR 0014](0014-repositories-read-by-the-server.md)) and says which one has the problem. The fix needs a working tree, a branch and the Git identity of a person. On a shared server, the developers would disturb each other. The assistant already runs on the computer of the developer, but did not know where each repository was.

## Decision

The server never changes code. The `conectar-repos` skill receives the folder where the developer keeps the projects, reads the `git remote` of each clone and writes `~/.config/casebase/repos.tsv` with the repository, folder and host. The instructions and the prompt of the MCP server tell the assistant to use that file, to work in a new branch and to ask before cloning.

## Alternatives considered

- **Only local clones, without reading on the server:** no code on the server, but the search would be as old as the last upload and miss what nobody cloned.
- **Working trees on the server:** nothing to install, but needs write access, isolation for each person and their Git identity.
- **Paths registered in the panel:** the browser cannot see the folders, and the server has no use for them.

## Consequences

- **Positive:** each developer uses their own access, branch and tools, and the paths never leave the computer.
- **Negative:** each developer installs the skill and scans again after cloning something new. The local clone can be behind the server.
