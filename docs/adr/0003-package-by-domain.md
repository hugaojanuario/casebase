# 3. Package by domain instead of hexagonal layers

- **Status:** Accepted
- **Date:** 2026-12-22

## Context

The first plan was a hexagonal layout (`domain`, `application`, `adapter/in`, `adapter/out`), with a domain free of any framework. In practice most of the knowledge base is CRUD plus search: separate domain objects, JPA entities and mappers would hold the same fields three times.

The author already keeps another Spring project organized by domain, and using one layout in both makes the code faster to read and review.

## Decision

- Each entity has its own package, `domain/<entity>/`, with `controller`, `dtos`, `enums`, `repository` and `service` below it.
- `config/` holds Spring configuration. `infra/` holds technical pieces without business rules (errors, redaction, storage).
- Entities are JPA classes with behavior and no setters. DTOs are records. Controllers never return entities.
- Interfaces exist only where there is more than one implementation: storage, embeddings, LLM and the knowledge client.
- ArchUnit checks the limits: nothing depends on controllers, `infra` does not know `domain`, services do not know the web layer, entities do not use Spring.

## Alternatives considered

- **Hexagonal architecture:** strongest isolation, but too many mappers for a CRUD-heavy context.
- **Package by layer (`controllers/`, `services/`):** simple, but one change touches every package and boundaries between entities disappear.

## Consequences

- **Positive:** everything about one concept is in one place, with far less mapping code.
- **Positive:** the parts that do change (AI provider, storage) are still behind interfaces.
- **Negative:** the domain depends on JPA annotations, so changing the persistence technology would touch it.
