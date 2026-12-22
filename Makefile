# Single source of truth mapping component implementations to Compose profiles
# and their corresponding internal Docker URLs.

STACK   ?= default
UI      ?= 1
WATCH   ?= 1
PGADMIN ?= 0

# Named stack presets (individual BOND/METADATA/QUEUE args still override these)
ifeq ($(STACK),default)
  BOND     ?= nodejs
  METADATA ?= nodejs
  QUEUE    ?= spring-sqs
else ifeq ($(STACK),nodejs)
  BOND     ?= nodejs
  METADATA ?= nodejs
  QUEUE    ?= kafkajs
else ifeq ($(STACK),nodejs-redis)
  BOND     ?= nodejs
  METADATA ?= nodejs
  QUEUE    ?= redis
else ifeq ($(STACK),spring)
  BOND     ?= spring-dynamodb
  METADATA ?= spring
  QUEUE    ?= spring-camel
else ifeq ($(STACK),spring-sqs)
  BOND     ?= spring-dynamodb
  METADATA ?= spring
  QUEUE    ?= spring-sqs
else ifeq ($(STACK),spring-postgresql)
  BOND     ?= spring-postgresql
  METADATA ?= spring
  QUEUE    ?= spring-camel
else
  $(error Unknown STACK '$(STACK)'. Valid values: default, nodejs, nodejs-redis, spring, spring-sqs, spring-postgresql)
endif

# Bond Movies API: profile + URL
BOND_PROFILE_nodejs            := bond-nodejs
BOND_URL_nodejs                := http://bond-movies-api-nodejs:3001
BOND_PROFILE_spring-dynamodb   := bond-spring-dynamodb
BOND_URL_spring-dynamodb       := http://bond-movies-api-spring-dynamodb:3002
BOND_PROFILE_spring-postgresql := bond-spring-postgresql
BOND_URL_spring-postgresql     := http://bond-movies-api-spring-postgresql:3003

# Metadata API: profile + URL
METADATA_PROFILE_nodejs := metadata-nodejs
METADATA_URL_nodejs     := http://movie-metadata-api-nodejs:3004
METADATA_PROFILE_spring := metadata-spring
METADATA_URL_spring     := http://movie-metadata-api-spring:3008

# Process Queue API: profile + URL
QUEUE_PROFILE_spring-sqs   := queue-spring-sqs
QUEUE_URL_spring-sqs       := http://review-updates-api-spring-sqs:3011
QUEUE_PROFILE_kafkajs      := queue-kafkajs
QUEUE_URL_kafkajs          := http://review-updates-api-nodejs-kafkajs-kafka:3006
QUEUE_PROFILE_redis        := queue-redis
QUEUE_URL_redis            := http://review-updates-api-nodejs-redis:3009
QUEUE_PROFILE_spring-camel := queue-spring-camel
QUEUE_URL_spring-camel     := http://review-updates-api-spring-camel-kafka:3010

# Resolve and validate selections
BOND_PROFILE        := $(BOND_PROFILE_$(BOND))
BOND_MOVIES_API_URL := $(BOND_URL_$(BOND))
ifeq ($(BOND_PROFILE),)
  $(error Unknown BOND '$(BOND)'. Valid values: nodejs, spring-dynamodb, spring-postgresql)
endif

METADATA_PROFILE       := $(METADATA_PROFILE_$(METADATA))
MOVIE_METADATA_API_URL := $(METADATA_URL_$(METADATA))
ifeq ($(METADATA_PROFILE),)
  $(error Unknown METADATA '$(METADATA)'. Valid values: nodejs, spring)
endif

QUEUE_PROFILE          := $(QUEUE_PROFILE_$(QUEUE))
REVIEW_UPDATES_API_URL := $(QUEUE_URL_$(QUEUE))
ifeq ($(QUEUE_PROFILE),)
  $(error Unknown QUEUE '$(QUEUE)'. Valid values: spring-sqs, kafkajs, redis, spring-camel)
endif

PROFILES_LIST := $(BOND_PROFILE) $(METADATA_PROFILE) $(QUEUE_PROFILE)
ifeq ($(UI),1)
  PROFILES_LIST += ui
endif
ifeq ($(WATCH),1)
  PROFILES_LIST += watch
endif
ifeq ($(PGADMIN),1)
  PROFILES_LIST += pgadmin
endif

empty :=
space := $(empty) $(empty)
comma := ,
COMPOSE_PROFILES := $(subst $(space),$(comma),$(strip $(PROFILES_LIST)))

COMPOSE_ENV := \
	COMPOSE_PROFILES=$(COMPOSE_PROFILES) \
	BOND_MOVIES_API_URL=$(BOND_MOVIES_API_URL) \
	MOVIE_METADATA_API_URL=$(MOVIE_METADATA_API_URL) \
	REVIEW_UPDATES_API_URL=$(REVIEW_UPDATES_API_URL)

.PHONY: up up-d up-build down config ps logs help

up:
	$(COMPOSE_ENV) docker compose up $(ARGS)

up-d:
	$(COMPOSE_ENV) docker compose up -d $(ARGS)

up-build:
	$(COMPOSE_ENV) docker compose up --build -d $(ARGS)

down:
	docker compose --profile '*' down $(ARGS)

config:
	$(COMPOSE_ENV) docker compose config $(ARGS)

ps:
	$(COMPOSE_ENV) docker compose ps $(ARGS)

logs:
	$(COMPOSE_ENV) docker compose logs -f $(ARGS)

help:
	@echo "Usage: make <target> [STACK=<preset>] [BOND=<impl>] [METADATA=<impl>] [QUEUE=<impl>] [UI=0|1] [WATCH=0|1] [PGADMIN=0|1]"
	@echo ""
	@echo "Targets:"
	@echo "  up        Start selected stack in foreground"
	@echo "  up-d      Start selected stack in background"
	@echo "  up-build  Build and start selected stack in background"
	@echo "  down      Stop and remove containers across all profiles"
	@echo "  config    Render resolved docker compose config"
	@echo "  ps        List containers for selected stack"
	@echo "  logs      Tail logs for selected stack"
	@echo ""
	@echo "STACK presets:"
	@echo "  default           bond-nodejs + metadata-nodejs + queue-spring-sqs"
	@echo "  nodejs            bond-nodejs + metadata-nodejs + queue-kafkajs"
	@echo "  nodejs-redis      bond-nodejs + metadata-nodejs + queue-redis"
	@echo "  spring            bond-spring-dynamodb + metadata-spring + queue-spring-camel"
	@echo "  spring-sqs        bond-spring-dynamodb + metadata-spring + queue-spring-sqs"
	@echo "  spring-postgresql bond-spring-postgresql + metadata-spring + queue-spring-camel"
	@echo ""
	@echo "Component overrides:"
	@echo "  BOND     = nodejs | spring-dynamodb | spring-postgresql"
	@echo "  METADATA = nodejs | spring"
	@echo "  QUEUE    = spring-sqs | kafkajs | redis | spring-camel"
