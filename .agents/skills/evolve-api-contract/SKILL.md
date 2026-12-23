---
name: evolve-api-contract
description: Evolve an existing Bond REST API contract across Bruno e2e tests and every implementation of that architectural role.
argument-hint: "[role: bond-movies | metadata | process-queue] [contract-change]"
---

# Evolve a Bond API Contract

Use this skill when adding fields, endpoints, status codes, or behavior changes to one of `bond`'s shared REST APIs.

## 1. Update Contract Tests First

- Edit or add `.bru` test files in the role's collection under `e2e-tests/`:
  - `e2e-tests/bond-movies-api/`
  - `e2e-tests/movie-metadata-api/`
  - `e2e-tests/process-queue-api/`
- Keep assertions implementation-agnostic (never depend on one runtime's internal DB or framework quirks).

## 2. Update Every Implementation of the Role

Update all active implementations for the affected role so they remain interchangeable behind the `:8080` seam:
- **Bond Movies API**: `bond-movies-api-nodejs`, `bond-movies-api-spring-dynamodb`, `bond-movies-api-spring-postgresql` (plus `fe/vanilla` if UI-facing).
- **Metadata API**: `movie-metadata-api-nodejs`, `movie-metadata-api-spring`.
- **Process Queue API**: `process-queue-spring-sqs`, `process-queue-kafkajs`, `process-queue-nodejs-redis`, `process-queue-spring-camel-kafka` (plus `watch-reviews` if the enqueue payload changes).

## 3. Verify Every Profile

1. Run `./scripts/verify.sh build-spring` and `./scripts/verify.sh check-nodejs`.
2. For each implementation profile of the changed role:
   - Run `docker compose --profile '*' down --remove-orphans` so no previous container holds the role alias.
   - Start the profile with `COMPOSE_PROFILES=<profile> docker compose up --build -d --remove-orphans`.
   - Run the corresponding Bruno script from `e2e-tests/package.json`.
3. Run `./scripts/verify.sh e2e-default-stack` to confirm full cross-service flow.

## 4. Document & Open PR

- Update `README.md` or `.speckit/memory/constitution.md` if endpoints or schemas changed.
- Include the list of verified profiles and Bruno results in the PR description.
