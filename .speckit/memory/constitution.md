# Constitution

This document establishes the foundational governance principles for the Bond project. All specifications, plans, and implementations must adhere to these non-negotiable standards.

## Purpose

This project is a playground for testing various components of a web application. The core requirement is to process updates to reviews, decorate them with metadata, and render this to the user.

## Architecture Principles

### Service Independence
- Maintain minimum dependencies between services
- Services must be independently deployable and replaceable
- Abstract underlying technologies behind APIs so new implementations can be tested without affecting consumers

### API Standards
- All APIs must be RESTful
- JSON is the only supported interchange format
- Each service exposes a single, well-defined responsibility

### Port Allocation
- Internal Docker seam: every API implementation listens on port `8080` inside Docker behind its role's network alias (`bond-movies-api`, `movie-metadata-api`, `review-updates-api`)
- Bond Movie API (host ports): 3001-3003 range
- Metadata API (host ports): 3004, 3008
- Process Queue API (host ports): 3006, 3009-3011 range
- UI (host port): 3007
- Infrastructure: AWS Emulator — DynamoDB & SQS (9297), PostgreSQL (5432), Redis (6375), Kafka (9092)

## Infrastructure Patterns

### Shared Infrastructure
- AWS Emulator (DynamoDB & SQS) is shared across Java and Node.js implementations
- Kafka is shared across all Kafka queue implementations
- Redis is shared across Metadata API and Redis queue implementations
- This enables direct comparison of different technology implementations

### Environment Configuration
- Each architectural role exposes a fixed internal Docker seam (network alias + port `8080`) wired in `docker-compose.yml`, so consumers never need URL changes when swapping implementations:
    - Bond Movies API (`http://bond-movies-api:8080`) - Main UI interface for retrieving and storing movie data
    - Movie Metadata (`http://movie-metadata-api:8080`) - Interface for retrieving and caching movie metadata
    - Process Queue (`http://review-updates-api:8080`) - Read, enrich, and persist movie reviews
    - Watch Reviews - Pick up reviews written by authors and enqueue them to `review-updates-api`
- It is possible to easily swap out one implementation of a REST interface for another by changing only `COMPOSE_PROFILES` in `.env`
- `BOND_ENV` controls operating environment (`local` or `docker`)

### Containerisation
- Docker is the primary deployment mechanism for local development
- Services must support both local and Docker environments

## Technology Stack

### Supported Runtimes
- Node.js for rapid prototyping and primary implementations
- Java with Spring Boot for enterprise patterns and Hibernate ORM

### Data Stores
- DynamoDB (via AWS Emulator) for NoSQL document storage
- PostgreSQL for relational data
- Redis for caching and lightweight queuing
- SQS (via AWS Emulator) and Kafka (KRaft mode) for message queuing

## Development Philosophy

### Experimentation First
- This is a playground - unit tests are not required
- Prioritise learning and experimentation over production readiness
- New technologies should be easy to introduce and compare

### End-to-End Testing
- E2E tests validate API contracts across all implementations
- Tests are implementation-agnostic - same tests run against Node.js and Spring
- Bruno is used for API testing (Git-friendly, no vendor lock-in)
- Tests live in `e2e-tests/` directory

### Implementation Swapping
- Multiple implementations of the same service type are encouraged
- Implementations are swapped using Docker Compose profiles configured in `.env`
- This enables A/B comparison of technologies and approaches

## Docker Compose Profiles

Each service has a profile. Configure `COMPOSE_PROFILES` in `.env` to choose which implementations run. Infrastructure starts automatically via `depends_on`.

### Usage

```sh
# Start the system
docker compose up

# Stop
docker compose down
```

### Switching Implementations

Edit `COMPOSE_PROFILES` in `.env` (or pass `COMPOSE_PROFILES=...` on the command line):

```sh
COMPOSE_PROFILES=bond-nodejs,metadata-nodejs,queue-spring-sqs,ui,watch
```

Inter-service URLs default to the fixed `:8080` role aliases (`http://bond-movies-api:8080`, `http://movie-metadata-api:8080`, `http://review-updates-api:8080`) in `docker-compose.yml` and do not need to be changed when swapping profiles. Always pass `--remove-orphans` (or run `docker compose --profile '*' down` first) when switching profiles on a running stack.

### Available Profiles

| API | Profile | Description |
|-----|---------|-------------|
| Bond Movies | `bond-nodejs` | Node.js + DynamoDB via AWS Emulator (host port 3001) |
| | `bond-spring-dynamodb` | Spring + DynamoDB via AWS Emulator (host port 3002) |
| | `bond-spring-postgresql` | Spring + PostgreSQL (host port 3003) |
| Metadata | `metadata-nodejs` | Node.js + Redis (host port 3004) |
| | `metadata-spring` | Spring + Redis (host port 3008) |
| Process Queue | `queue-spring-sqs` | Spring + Spring Cloud AWS SQS via AWS Emulator (host port 3011, default) |
| | `queue-kafkajs` | Node.js + kafkajs (host port 3006) |
| | `queue-redis` | Node.js + Redis (host port 3009) |
| | `queue-spring-camel` | Spring + Camel + Kafka (host port 3010) |
| UI | `ui` | Vanilla JS (host port 3007) |
| Watch | `watch` | File watcher service |
| Tools | `pgadmin` | PostgreSQL admin UI (host port 5050) |

### Benefits

- Simple command: just `docker compose up`
- All configuration in one place (`.env`)
- Infrastructure starts automatically via `depends_on`
- Native Docker Compose feature via COMPOSE_PROFILES

## Component Responsibilities

### Bond Movie API
- Stores and retrieves Bond movie data
- Focus: testing web frameworks and database implementations

### Metadata API
- Caches metadata from external APIs (TMDB, OMDB)
- Focus: testing cache infrastructure and caching libraries

### Review Updates API
- Processes updated Bond movie reviews via message queue
- Focus: testing queue implementations (Spring Cloud AWS SQS, kafkajs, Redis, Camel + Kafka)

### Watch Reviews
- File watcher for markdown review files
- Converts markdown to HTML

### UI
- End-user interface for consuming the RESTful API. Two implementations
    - Vanilla JavaScript implementation
    - React implementation

## E2E Testing

End-to-end API tests ensure all implementations conform to the same API contract.

### Technology

- **Bruno** - Open-source API client with Git-friendly `.bru` files
- Tests stored in `e2e-tests/` directory
- Environment files for each implementation (nodejs, spring-dynamodb, spring-postgresql)

### Structure

```
e2e-tests/
  package.json              # Bruno CLI dependency and test scripts
  bond-movies-api/          # Bond Movies API tests (nodejs, spring-dynamodb, spring-postgresql)
  movie-metadata-api/       # Metadata API tests (nodejs, spring)
  process-queue-api/        # Process Queue API tests (spring-sqs, kafkajs, redis, spring-camel)
```

### Running Tests

```sh
cd e2e-tests
npm install
npm run test:bond-movies:nodejs          # Test Node.js implementation
npm run test:bond-movies:spring-dynamodb # Test Spring DynamoDB implementation
```

### Adding Tests for New APIs

1. Create collection folder under `e2e-tests/`
2. Add `bruno.json` collection config
3. Add environment files for each implementation
4. Create test `.bru` files with assertions
5. Add npm scripts to `package.json`
