# 15. Private repositories are read through a GitHub App

- **Status:** Accepted
- **Date:** 2026-12-22

## Context

Most repositories of a team are private and belong to an organization. The only way in was a token in the environment ([ADR 0014](0014-repositories-read-by-the-server.md)): someone had to create it, it belonged to a person, and it could not be changed from the panel.

## Decision

The panel registers a GitHub App from a manifest. The administrator confirms it on GitHub, installs it in the account or organization, and chooses the repositories there. When the person is not an owner of the organization, GitHub sends the request to the owners.

- **Permissions:** only read access to contents and metadata. No webhook.
- **Tokens:** for each read the server asks for a token that lasts one hour and reads that repository only.
- **Private key:** encrypted in the database with AES-GCM. The key comes from `CASEBASE_SECRET_KEY`, or from `CASEBASE_API_KEY` without it.
- **Public app by default:** GitHub only lets a private app be installed in the account that owns it. An app created in an organization is private.

## Alternatives considered

- **OAuth login:** its `repo` scope also gives write access, and to everything the person reaches.
- **Personal token in the panel:** simpler, but it expires, belongs to a person and depends on the rules of each organization.
- **One app for every installation of casebase:** no registration step, but needs a central server that holds the key.

## Consequences

- **Positive:** no token to copy, the organization sees and controls the access, and it survives the departure of a person when the organization owns the app.
- **Negative:** works only with github.com. Other servers still use `GIT_HOST` and `GIT_TOKEN`. Changing the secret key requires connecting again. Someone else may install a public app; their repositories would only appear in the list, and are never read until an administrator adds them.
