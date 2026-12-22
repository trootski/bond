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
        QueueAPI["Review Updates API"]
        Queue[("Queue")]
        MetadataAPI["Metadata API"]
        Cache[("Cache")]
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
    Watch -->|"POST /v1/bond-movie-events<br/>/review-updates/enqueue"| QueueAPI

    QueueAPI <-->|"enqueue / consume"| Queue
    QueueAPI -->|"GET /api/v1/movies/:title"| MetadataAPI
    QueueAPI -->|"PUT /v1/bond-movies/:title"| BondAPI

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

Metadata API which caches metadata taken from an external API. The primary focus of this service is to test cache infrastructure and caching libraries. There are two supported metadata stores; a) [The Movie Database](https://www.themoviedb.org) b) [The Open Movie Database](http://www.omdbapi.com).

 * Node.js (Port: 3004) + node redis + Redis (Port: 6375)
 * Java (Port: 3008) + Spring Boot + Redis (Port: 6375)

## Process Queue API

Queue API which processes updated Bond movie reviews.

 * Node.js (Port: 3006) + kafkajs + Kafka (Shared) (Port: 9092)
 * Node.js (Port: 3009) + Redis (Port: 6375)
 * Java (Port: 3010) + Spring Boot + Camel + Kafka (Shared) (Port: 9092)
 * Java (Port: 3011) + Spring Boot + Spring Cloud AWS SQS via AWS Emulator (Shared) (Port: 9297)

## Watch Reviews

RESTful API for accessing Bond movie reviews with their metadata

 * Node.js + glob-watcher + showdown

## UI

UI for the end user to consume the RESTful API

 * Node.js (Port: 3007) + Vanilla js

# Running the System

## Quick Start

```sh
docker compose up
```

This starts services based on `COMPOSE_PROFILES` in `.env`. Infrastructure (AWS Emulator, Redis, Kafka, PostgreSQL) starts automatically via `depends_on`.

## Switching Implementations

Each architectural role exposes a fixed internal Docker seam (network alias + port `8080`), so consumers never need to change when you swap implementations:

| Role | Internal Seam URL |
|------|-------------------|
| Bond Movies API | `http://bond-movies-api:8080` |
| Metadata API | `http://movie-metadata-api:8080` |
| Process Queue API | `http://review-updates-api:8080` |

To swap any implementation (or mix languages across roles), change only `COMPOSE_PROFILES` in `.env` — or pass `--profile` on the command line:

```sh
# .env
COMPOSE_PROFILES=bond-nodejs,metadata-nodejs,queue-spring-sqs,ui,watch
```

```sh
# Example: Spring PostgreSQL Bond API + Node.js Metadata API + Redis Queue
COMPOSE_PROFILES=bond-spring-postgresql,metadata-nodejs,queue-redis,ui,watch docker compose up --remove-orphans
```

Always pass `--remove-orphans` (or run `docker compose --profile '*' down` first) when switching profiles on a running stack so the previous implementation's container does not remain attached to the same role alias.

To add a new implementation in any language (e.g. Go, Rust), configure it to listen on port `8080` inside Docker and give it the role's network alias (`bond-movies-api`, `movie-metadata-api`, or `review-updates-api`) plus a profile in `docker-compose.yml`.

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

Note: Spring services require Maven builds first:
```sh
mvn -q -B package -DskipTests -pl '!movie-metadata-api-spring'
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

`.env` configures `COMPOSE_PROFILES` and `BOND_ENV`. Inter-service URLs are wired directly to the role network aliases in `docker-compose.yml` and do not need to be changed when swapping implementations.

Name | Default | Description
--- | ---| ---
BOND_ENV | local | The current operating environment. `local` (default) and `docker` are supported.
BOND_MOVIES_API_URL | http://bond-movies-api:8080 | Fixed internal Docker seam for whichever Bond Movies API profile is active
MOVIE_METADATA_API_URL | http://movie-metadata-api:8080 | Fixed internal Docker seam for whichever Metadata API profile is active
REVIEW_UPDATES_API_URL | http://review-updates-api:8080 | Fixed internal Docker seam for whichever Process Queue API profile is active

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
