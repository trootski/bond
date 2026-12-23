---
name: add-service-implementation
description: Scaffold and wire a new language or framework implementation for a Bond architectural role, complete with Compose profile, :8080 seam, and Bruno e2e verification.
argument-hint: "[role: bond-movies | metadata | process-queue] [tech-stack]"
---

# Add a New Bond Service Implementation

Use this skill when adding a new implementation of one of `bond`'s interchangeable architectural roles (`bond-movies-api`, `movie-metadata-api`, or `review-updates-api`).

## 1. Confirm Role Contract & Seam

Read `.speckit/memory/constitution.md` and the existing Bruno contract tests in `e2e-tests/` for the target role before writing code:

| Role | Internal Seam | Bruno Collection | Reference Implementations |
|---|---|---|---|
| Bond Movies API | `http://bond-movies-api:8080` | `e2e-tests/bond-movies-api/` | `bond-movies-api-nodejs/`, `bond-movies-api-spring-postgresql/` |
| Metadata API | `http://movie-metadata-api:8080` | `e2e-tests/movie-metadata-api/` | `movie-metadata-api-nodejs/`, `movie-metadata-api-spring/` |
| Process Queue API | `http://review-updates-api:8080` | `e2e-tests/process-queue-api/` | `process-queue-spring-sqs/`, `process-queue-kafkajs/` |

## 2. Scaffold the Service

- Place the service in a top-level directory following existing naming (`<role>-<runtime>-<datastore>`, e.g. `bond-movies-api-go-postgresql`).
- Listen on port `8080` inside Docker (respecting `PORT` / `SERVER_PORT` env vars) and support both `BOND_ENV=local` and `BOND_ENV=docker`.
- All endpoints must be RESTful with JSON request/response payloads matching the Bruno assertions.
- For downstream calls (Process Queue API), read `BOND_MOVIES_API_URL` and `MOVIE_METADATA_API_URL` from environment variables (defaulting to `http://bond-movies-api:8080` and `http://movie-metadata-api:8080`).
- Include a clean `Dockerfile`. If adding a Maven/Spring module, register it in root `pom.xml`.

## 3. Wire Docker Compose

Update `docker-compose.yml`:
- Assign a unique profile name (e.g. `bond-go-postgresql`).
- Attach the role's fixed network alias (`bond-movies-api`, `movie-metadata-api`, or `review-updates-api`) under `networks.default.aliases`.
- Map an unused host port in the role's range to container port `8080`.
- Declare infrastructure dependencies with `depends_on` (using `condition: service_healthy` for `aws-emulator`).

## 4. Add Bruno Environment & Update Docs

- Add `e2e-tests/<collection>/environments/<env-name>.bru` pointing `baseUrl` at the new host port.
- Add an npm test script in `e2e-tests/package.json` and include it in `test:all`.
- Add the new profile to `README.md` and `.speckit/memory/constitution.md`.
- If the new profile is a Bond Movies API implementation, add it to `scripts/verify.sh`.

## 5. Verify End-to-End

1. If Spring/Maven: run `./scripts/verify.sh build-spring`.
2. Tear down any running stack: `docker compose --profile '*' down --remove-orphans`.
3. Boot the new profile (plus required downstream/upstream profiles for queue tests):
   `COMPOSE_PROFILES=<new-profile,...> docker compose up --build -d --remove-orphans`
4. Run the role's Bruno test suite in `e2e-tests/` and confirm every assertion passes.
5. Tear down cleanly and open a PR summarizing the new profile, host port, and verification output.
