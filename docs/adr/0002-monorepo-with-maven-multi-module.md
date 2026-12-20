# 2. Monorepo with a Maven multi-module build

- **Status:** Accepted
- **Date:** 2026-12-20

## Context

casebase will have several deployables (`knowledge-api`, `knowledge-worker`, `triage-service`), a shared library (event contracts), command-line tools (`github-importer`, `eval-runner`) and infrastructure code (Docker Compose, Terraform).

It is developed by a single person, and many changes cross module boundaries. For example, changing an event contract touches the producer, the consumer and the shared library at the same time.

## Decision

- **One Git repository** for all services, libraries, tools and infrastructure.
- **Maven multi-module build:** a root `pom.xml` (`casebase-parent`) inherits from `spring-boot-starter-parent`, sets the Java version and manages shared dependency versions.
- **Modules grouped by bounded context:** `knowledge/`, `triage/`, `libs/`, `tools/`.
- **Maven Wrapper** at the root, so the build does not depend on a local Maven install.
- **One CI pipeline** builds and tests every module.

## Alternatives considered

- **Polyrepo (one repository per service):** independent versioning and deploys, but a cross-service change needs several PRs, and shared contracts must be published as artifacts. Too much overhead for one developer.
- **Gradle multi-project:** faster incremental builds and more flexible, but Maven is more common in banks, fintechs and ERP companies, and its build files are easier to read for most reviewers.
- **Single module (one application):** the simplest option, but with no clear boundary between contexts, and the API and the worker could not be deployed separately.

## Consequences

- **Positive:** atomic changes across modules (one PR updates the contract, the producer and the consumer).
- **Positive:** dependency versions (Spring Boot, Spring AI, Testcontainers) are defined in one place.
- **Positive:** reviewers see the whole system in one place.
- **Negative:** CI builds everything on every change. Acceptable at this size; can be narrowed later with `-pl` / `-am`.
- **Negative:** all modules share one version number. Acceptable, since they are released together.
- **Negative:** nothing stops a module from depending on another by accident, so boundaries must be enforced on purpose (explicit module dependencies and ArchUnit tests).
