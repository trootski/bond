# AGENTS.md

Operating guide for coding agents working on `trootski/bond`.

## Architecture & Role Seams

`bond` is a polyglot microservice playground where multiple implementations of the same architectural role can be swapped via `COMPOSE_PROFILES` in `.env` without changing consumers.

Every API implementation listens on port `8080` inside Docker behind its role's network alias in `docker-compose.yml`:

| Role | Internal Docker Seam | Current Profiles (Host Ports) |
|---|---|---|
| Bond Movies API | `http://bond-movies-api:8080` | `bond-nodejs` (3001), `bond-spring-dynamodb` (3002), `bond-spring-postgresql` (3003) |
| Metadata API | `http://movie-metadata-api:8080` | `metadata-nodejs` (3004), `metadata-spring` (3008) |
| Process Queue API | `http://review-updates-api:8080` | `queue-spring-sqs` (3011, default), `queue-kafkajs` (3006), `queue-redis` (3009), `queue-spring-camel` (3010) |
| UI / Watch | — | `ui` (3007), `watch` |

Governance principles live in `.speckit/memory/constitution.md`. All APIs are RESTful with JSON interchange, and services stay loosely coupled behind these seams.

## Build & Verification Commands

Use `./scripts/verify.sh` as the single entrypoint for both local sessions and private CI:

- `./scripts/verify.sh build-spring` — builds all Spring Boot modules via system `mvn -q -B package -DskipTests` (do **not** use `./mvnw`; `.mvn` is gitignored).
- `./scripts/verify.sh check-nodejs` — syntax-checks all Node.js service `.js` files with `node --check`.
- `./scripts/verify.sh e2e-bond-movies <profile>` — boots a single Bond Movies API profile (`bond-nodejs`, `bond-spring-dynamodb`, or `bond-spring-postgresql`), waits for readiness, runs its Bruno suite in `e2e-tests/`, and tears down.
- `./scripts/verify.sh e2e-default-stack` — boots the default stack (`bond-nodejs,metadata-nodejs,queue-spring-sqs,ui,watch`), waits for readiness, runs the `bond-movies:nodejs`, `metadata:nodejs`, and `process-queue:spring-sqs` Bruno suites, and tears down.

## Docker Compose Gotchas

- Always pass `--remove-orphans` (or run `docker compose --profile '*' down` first) when switching profiles so an older implementation does not remain attached to the same role alias.
- Spring services require `mvn -q -B package -DskipTests` before `docker compose up --build`.
- If `aws-emulator` is recreated, restart dependent clients (`bond-movies-api-nodejs`, `bond-movies-api-spring-dynamodb`, `review-updates-api-spring-sqs`) to pick up fresh emulator credentials.
- `watch-reviews` enqueues markdown reviews once at startup; if the UI is empty after the queue service becomes healthy, run `docker compose restart watch-reviews`.
- If Docker Hub returns HTTP 429, pull `mirror.gcr.io/<image>`, `docker tag` it to the Docker Hub name, and pass `--pull never`.

## Testing Rules

- Unit tests are optional (this is an experimentation playground), but **Bruno API contract tests in `e2e-tests/` are required** to prove implementations conform to the role contract.
- Every PR touching a service, `docker-compose.yml`, or `e2e-tests/` must run the relevant `./scripts/verify.sh` checks before opening or updating the PR.

## Repo Skills

Reusable workflows live in `.agents/skills/`:
- `add-service-implementation` — scaffold and wire a new language/framework implementation of a role
- `evolve-api-contract` — update an API contract, Bruno tests, and all implementations of that role
- `verify-bond-stack` — run deterministic build and Bruno e2e verification
