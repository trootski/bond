# What is this

This project is intended to provide a playground for testing various components of a web application.

The requirement for the application is to process updates to reviews, decorate them with metadata and render this to the user.

```mermaid
flowchart TB
    User([User])
    ReviewAuthor([Review Author])

    UI["UI"]

    subgraph Ingestion["Review Ingestion"]
        FS[("File System")]
        Watch["Watch Reviews"]
    end

    subgraph Core["Core Services"]
        BondAPI["Bond Movie API"]
        BondDB[("BondMovies DB")]
        Worker["Review Updates Worker"]
        Queue[("Queue")]
        MetadataAPI["Metadata API"]
        Cache["In-process cache"]
    end

    subgraph External["External APIs"]
        OMDB["OMDb"]
        TMDB["TMDb"]
    end

    User --> UI
    UI -->|"GET /v1/bond-movies"| BondAPI
    BondAPI --> BondDB

    ReviewAuthor --> FS
    FS -->|"fs: read review"| Watch
    Watch -->|"publish"| Queue
    Queue -->|"consume"| Worker
    Worker -->|"GET /api/v1/movies/:title"| MetadataAPI
    Worker -->|"PUT /v1/bond-movies/:title"| BondAPI

    MetadataAPI <--> Cache
    MetadataAPI --> OMDB
    MetadataAPI --> TMDB
```

This allows me to implement a simple version of a series of components and from there either a) test a new technolgy as part of a system b) learn about a new system.

Some of the derired traits of the system are;

 * Minimum number of dependencies between services
 * Abstract the underlying technologies behind APIs used so new ones can be tested
 * No tests are required, this is a playground
 * The APIs are all RESTful with JSON as the interchange format

# Components

## Bond Movie API

Command Application that monitors local markdown files for changes. The primary focus of this to test web frameworks and database implementations.

  * Node.js (Port: 3001) + DynamoDB via AWS Emulator (Shared) (Port: 9297)
  * Java (Port: 3002) + Spring Boot + DynamoDB via AWS Emulator (Shared) (Port: 9297)
  * Java (Port: 3003) + Spring Boot + Hibernate + PostgreSQL (Port: 5432)

## Metadata API

Metadata API which caches metadata taken from an external API. The primary focus of this service is to test caching libraries. There are two supported metadata stores; a) [The Movie Database](https://www.themoviedb.org) b) [The Open Movie Database](http://www.omdbapi.com).

 * Node.js (Port: 3004) + lru-cache (in-process)
 * Java (Port: 3008) + Spring Boot + Caffeine (in-process)

## Process Queue Workers

Workers which read updated Bond movie reviews from a queue, add metadata and save them to the Bond Movies API. Each Kafka worker has its own topic and consumer group.

 * Node.js (worker only, no port) + kafkajs + Kafka (Shared) (Port: 9092)
 * Java (worker only, no port) + Spring Boot + Camel + Kafka (Shared) (Port: 9092)
 * Java (worker only, no port) + Spring Boot + Spring Cloud AWS SQS via AWS Emulator (Shared) (Port: 9297)

## Watch Reviews

Watches the review files, converts them to HTML and publishes them to the active queue, retrying until each send succeeds. Queue names and brokers are set in `watch-reviews/config/config.json`.

 * Node.js + glob-watcher + showdown + AWS SDK (SQS) + kafkajs (Kafka)

## UI

UI for the end user to consume the RESTful API

 * Node.js (Port: 3007) + Vanilla js

# Running the System

## Quick Start

```sh
docker compose up
```

This starts services based on `COMPOSE_PROFILES` in `.env`. Infrastructure (AWS Emulator, Kafka, PostgreSQL) starts automatically via `depends_on`.

## Switching Implementations

Each architectural role exposes a fixed internal Docker seam (network alias + port `8080`), so consumers never need to change when you swap implementations:

| Role | Internal Seam URL |
|------|-------------------|
| Bond Movies API | `http://bond-movies-api:8080` |
| Metadata API | `http://movie-metadata-api:8080` |

To swap any implementation (or mix languages across roles), change only `COMPOSE_PROFILES`, either in `.env` or on the command line:

```sh
# .env
COMPOSE_PROFILES=bond-nodejs,metadata-nodejs,queue-spring-sqs,ui,watch
```

```sh
# Example: Spring PostgreSQL Bond API + Node.js Metadata API + kafkajs Queue
COMPOSE_PROFILES=bond-spring-postgresql,metadata-nodejs,queue-kafkajs,ui,watch docker compose up --remove-orphans
```

`watch-reviews` publishes straight to the queue of whichever `queue-*` profile is in `COMPOSE_PROFILES`, so enable exactly one. Docker Compose's `--profile` flag does not update that variable: if you use it to pick a queue, also set `REVIEW_QUEUE` (e.g. `REVIEW_QUEUE=queue-kafkajs`).

Always pass `--remove-orphans` (or run `docker compose --profile '*' down` first) when switching profiles on a running stack so the previous implementation's container does not remain attached to the same role alias.

To add a new implementation in any language (e.g. Go, Rust), configure it to listen on port `8080` inside Docker and give it the role's network alias (`bond-movies-api` or `movie-metadata-api`) plus a profile in `docker-compose.yml`. A new queue worker needs no port or alias: add its profile, then add its broker and queue name under `queues` in `watch-reviews/config/config.json`.

### Available Profiles

| API | Profile | Description |
|-----|---------|-------------|
| Bond Movies | `bond-nodejs` | Node.js + DynamoDB via AWS Emulator (host port 3001) |
| | `bond-spring-dynamodb` | Spring + DynamoDB via AWS Emulator (host port 3002) |
| | `bond-spring-postgresql` | Spring + PostgreSQL (host port 3003) |
| Metadata | `metadata-nodejs` | Node.js + lru-cache (host port 3004) |
| | `metadata-spring` | Spring + Caffeine (host port 3008) |
| Process Queue | `queue-spring-sqs` | Spring + Spring Cloud AWS SQS via AWS Emulator (worker only, default) |
| | `queue-kafkajs` | Node.js + kafkajs (worker only) |
| | `queue-spring-camel` | Spring + Camel + Kafka (worker only) |
| UI | `ui` | Vanilla JS (host port 3007) |
| Watch | `watch` | File watcher service |
| Tools | `pgadmin` | PostgreSQL admin UI (host port 5050) |

Note: Spring services require Maven builds first:
```sh
mvn -q -B package -DskipTests
```

# E2E Testing

End-to-end API tests using [Bruno](https://www.usebruno.com/) ensure all implementations conform to the same API contract.

## Setup

```sh
cd e2e-tests
npm install
```

## Run Tests

```sh
# Test Bond Movies API against Node.js implementation
npm run test:bond-movies:nodejs

# Test against Spring + DynamoDB implementation
npm run test:bond-movies:spring-dynamodb

# Test against Spring + PostgreSQL implementation
npm run test:bond-movies:spring-postgresql
```

## Using Bruno GUI

1. Download Bruno from https://www.usebruno.com/
2. Open Collection → select `e2e-tests/bond-movies-api`
3. Select environment from dropdown
4. Run tests

Tests are reusable across implementations - the same test suite validates that Node.js and Spring implementations behave identically.

# Environment Variables

`.env` configures `COMPOSE_PROFILES` and `BOND_ENV`. Inter-service API URLs are wired directly to the role network aliases in `docker-compose.yml` and do not need to be changed when swapping implementations.

Name | Default | Description
--- | ---| ---
BOND_ENV | local | The current operating environment. `local` (default) and `docker` are supported.
BOND_MOVIES_API_URL | http://bond-movies-api:8080 | Fixed internal Docker seam for whichever Bond Movies API profile is active
MOVIE_METADATA_API_URL | http://movie-metadata-api:8080 | Fixed internal Docker seam for whichever Metadata API profile is active
REVIEW_QUEUE | taken from `COMPOSE_PROFILES` | The queue profile `watch-reviews` publishes to, e.g. `queue-spring-sqs`

# Kafka

It is sometimes desirable to interact with Kafka directly. The following commands can be used to perform some standard tasks;

## List Topics

```sh
docker exec -it $(docker ps -aqf "name=kafka1") kafka-topics --list --bootstrap-server localhost:9092
```

## Create the Bond Movie topic

```sh
docker exec -it $(docker ps -aqf "name=kafka1") kafka-topics --create --topic BondMoviesToBeProcessed --bootstrap-server localhost:9092
```

## Describe Bond Movie topic

```sh
docker exec -it $(docker ps -aqf "name=kafka1") kafka-topics --describe --topic BondMoviesToBeProcessed --bootstrap-server localhost:9092
```

## List all queued items and listen for new items

```sh
docker exec -it $(docker ps -aqf "name=kafka1") kafka-console-consumer --topic BondMoviesToBeProcessed --from-beginning --bootstrap-server localhost:9092
```

## Interactive prompt to directly inject new items

```sh
docker exec -it $(docker ps -aqf "name=kafka1") kafka-console-producer --topic BondMoviesToBeProcessed --broker-list localhost:9092
```
