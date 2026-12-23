---
name: verify-bond-stack
description: Deterministically build and run Bruno API contract tests against Bond Docker Compose profiles using scripts/verify.sh.
argument-hint: "[build-spring | check-nodejs | e2e-bond-movies <profile> | e2e-default-stack | all]"
---

# Verify Bond Stack

Run deterministic build and contract checks via `./scripts/verify.sh`.

## Standard Verification Steps

1. **Spring build**: `./scripts/verify.sh build-spring` (uses system `mvn`, never `./mvnw`).
2. **Node.js syntax & deps**: `./scripts/verify.sh check-nodejs`.
3. **Bond Movies API contract matrix**:
   - `./scripts/verify.sh e2e-bond-movies bond-nodejs`
   - `./scripts/verify.sh e2e-bond-movies bond-spring-dynamodb`
   - `./scripts/verify.sh e2e-bond-movies bond-spring-postgresql`
4. **Default full-stack e2e**:
   - `./scripts/verify.sh e2e-default-stack`

## Troubleshooting

- **Docker Hub 429 rate limits**: pull `mirror.gcr.io/<image>`, `docker tag` it to the Docker Hub name, and retry with `--pull never`.
- **Stale role alias**: run `docker compose --profile '*' down --remove-orphans` before switching profiles.
- **AWS Emulator credentials**: if `aws-emulator` was recreated without restarting dependent clients, run `docker compose restart bond-movies-api-nodejs bond-movies-api-spring-dynamodb review-updates-api-spring-sqs`.
- **Empty UI after boot**: `watch-reviews` enqueues reviews once at startup; run `docker compose restart watch-reviews` after the queue service is ready.
