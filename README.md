# What is this

This project is intended to provide a playground for testing various components of a web application.

The requirement for the application is to process updates to reviews, decorate them with metadata and render this to the user.

![System layout for project](docs/images/system-layout.png)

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
make up
```

Or run `docker compose up` directly for the default stack (`COMPOSE_PROFILES` in `.env`: `bond-nodejs`, `metadata-nodejs`, `queue-spring-sqs`, `ui`, `watch`). Infrastructure (AWS Emulator, Redis, Kafka, PostgreSQL) starts automatically via `depends_on`.

## Switching Implementations

Use `make` to switch stacks or swap individual implementations. The `Makefile` derives both `COMPOSE_PROFILES` and the matching internal service URLs (`BOND_MOVIES_API_URL`, `MOVIE_METADATA_API_URL`, `REVIEW_UPDATES_API_URL`) from a single selection so profiles and URLs cannot drift out of sync.

### Stack Presets

```sh
make up STACK=default            # bond-nodejs + metadata-nodejs + queue-spring-sqs
make up STACK=nodejs             # bond-nodejs + metadata-nodejs + queue-kafkajs
make up STACK=nodejs-redis       # bond-nodejs + metadata-nodejs + queue-redis
make up STACK=spring             # bond-spring-dynamodb + metadata-nodejs + queue-spring-camel
make up STACK=spring-sqs         # bond-spring-dynamodb + metadata-nodejs + queue-spring-sqs
make up STACK=spring-postgresql  # bond-spring-postgresql + metadata-nodejs + queue-spring-camel
```

### Mixing Individual Components

Override any component on its own (or on top of a `STACK` preset):

```sh
make up BOND=spring-postgresql
make up QUEUE=redis
make up BOND=spring-dynamodb METADATA=spring QUEUE=spring-sqs
make up STACK=spring-postgresql PGADMIN=1
```

Inspect the rendered Compose configuration before starting:

```sh
make config STACK=spring
```

Stop containers across all profiles:

```sh
make down
```

### Available Profiles

| API | `Makefile` Option | Profile | Description |
|-----|-------------------|---------|-------------|
| Bond Movies | `BOND=nodejs` | `bond-nodejs` | Node.js + DynamoDB via AWS Emulator (port 3001) |
| | `BOND=spring-dynamodb` | `bond-spring-dynamodb` | Spring + DynamoDB via AWS Emulator (port 3002) |
| | `BOND=spring-postgresql` | `bond-spring-postgresql` | Spring + PostgreSQL (port 3003) |
| Metadata | `METADATA=nodejs` | `metadata-nodejs` | Node.js + Redis (port 3004) |
| | `METADATA=spring` | `metadata-spring` | Spring + Redis (port 3008) |
| Process Queue | `QUEUE=spring-sqs` | `queue-spring-sqs` | Spring + Spring Cloud AWS SQS via AWS Emulator (port 3011, default) |
| | `QUEUE=kafkajs` | `queue-kafkajs` | Node.js + kafkajs (port 3006) |
| | `QUEUE=redis` | `queue-redis` | Node.js + Redis (port 3009) |
| | `QUEUE=spring-camel` | `queue-spring-camel` | Spring + Camel + Kafka (port 3010) |
| UI | `UI=1` (default) | `ui` | Vanilla JS (port 3007) |
| Watch | `WATCH=1` (default) | `watch` | File watcher service |
| Tools | `PGADMIN=1` | `pgadmin` | PostgreSQL admin UI (port 5050) |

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

`.env` sets `COMPOSE_PROFILES` (for direct `docker compose` usage) and `BOND_ENV`. Inter-service URLs are derived automatically by the `Makefile` from your selected stack/components, with defaults in `docker-compose.yml` matching the default `.env` profiles.

Name | Default | Description
--- | ---| ---
BOND_ENV | local | The current operating environment. `local` (default) and `docker` are supported.
BOND_MOVIES_API_URL | http://bond-movies-api-nodejs:3001 | Derived automatically from `BOND` (or `STACK`); internal Docker URL for the Bond Movies API service
MOVIE_METADATA_API_URL | http://movie-metadata-api-nodejs:3004 | Derived automatically from `METADATA` (or `STACK`); internal Docker URL for the Metadata API service
REVIEW_UPDATES_API_URL | http://review-updates-api-spring-sqs:3011 | Derived automatically from `QUEUE` (or `STACK`); internal Docker URL for the Process Queue API service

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
