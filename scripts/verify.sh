#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

if ! command -v node >/dev/null 2>&1 && [ -s "${HOME}/.nvm/nvm.sh" ]; then
  # shellcheck disable=SC1091
  . "${HOME}/.nvm/nvm.sh"
fi

NODE_SERVICES=(
  bond-movies-api-nodejs
  movie-metadata-api-nodejs
  process-queue-kafkajs
  process-queue-nodejs-redis
  watch-reviews
)

usage() {
  cat <<'EOF'
Usage: ./scripts/verify.sh <command> [args]

Commands:
  build-spring                     Build all Spring Boot modules with Maven
  check-nodejs                     Install (if needed) and syntax-check all Node.js services
  e2e-bond-movies <profile>        Run Bruno contract tests for one Bond Movies profile
                                   (bond-nodejs | bond-spring-dynamodb | bond-spring-postgresql)
  e2e-default-stack                Boot default stack and run Bruno e2e suites
  all                              Run build-spring, check-nodejs, all e2e-bond-movies, and e2e-default-stack
EOF
}

wait_for_http() {
  local name="$1"
  local url="$2"
  local attempts="${3:-45}"
  local delay="${4:-2}"

  echo "Waiting for ${name} at ${url}..."
  for ((i = 1; i <= attempts; i++)); do
    if curl -sS -o /dev/null --max-time 3 "$url" 2>/dev/null; then
      echo "${name} is reachable."
      return 0
    fi
    sleep "$delay"
  done

  echo "ERROR: ${name} did not become reachable at ${url} after $((attempts * delay))s" >&2
  docker compose --profile '*' ps >&2 || true
  docker compose --profile '*' logs --tail=80 >&2 || true
  return 1
}

ensure_e2e_deps() {
  if [ ! -d "$ROOT_DIR/e2e-tests/node_modules" ]; then
    (cd "$ROOT_DIR/e2e-tests" && npm install --no-audit --no-fund)
  fi
}

cleanup_stack() {
  docker compose --profile '*' down --remove-orphans >/dev/null 2>&1 || true
}

cmd_build_spring() {
  echo "==> Building all Spring Boot modules"
  mvn -q -B package -DskipTests
}

cmd_check_nodejs() {
  echo "==> Checking Node.js services"
  for dir in "${NODE_SERVICES[@]}"; do
    echo "  -> $dir"
    if [ ! -d "$ROOT_DIR/$dir/node_modules" ]; then
      (cd "$ROOT_DIR/$dir" && npm install --no-audit --no-fund)
    fi
    while IFS= read -r -d '' jsfile; do
      node --check "$jsfile"
    done < <(find "$ROOT_DIR/$dir/app" -type f -name '*.js' -print0 2>/dev/null)
  done
  ensure_e2e_deps
}

cmd_e2e_bond_movies() {
  local profile="${1:-}"
  local service=""
  local port=""
  local npm_script=""

  case "$profile" in
    bond-nodejs)
      service="bond-movies-api-nodejs"
      port=3001
      npm_script="test:bond-movies:nodejs"
      ;;
    bond-spring-dynamodb)
      service="bond-movies-api-spring-dynamodb"
      port=3002
      npm_script="test:bond-movies:spring-dynamodb"
      ;;
    bond-spring-postgresql)
      service="bond-movies-api-spring-postgresql"
      port=3003
      npm_script="test:bond-movies:spring-postgresql"
      ;;
    *)
      echo "ERROR: unknown profile '${profile}'. Expected: bond-nodejs | bond-spring-dynamodb | bond-spring-postgresql" >&2
      exit 1
      ;;
  esac

  ensure_e2e_deps
  trap cleanup_stack EXIT
  cleanup_stack

  echo "==> Starting profile: ${profile} (${service})"
  COMPOSE_PROFILES="$profile" docker compose up --build -d --remove-orphans "$service"
  wait_for_http "$profile" "http://localhost:${port}/v1/bond-movies" 60 2

  echo "==> Running Bruno suite: ${npm_script}"
  (cd "$ROOT_DIR/e2e-tests" && npm run "$npm_script")
}

cmd_e2e_default_stack() {
  ensure_e2e_deps
  trap cleanup_stack EXIT
  cleanup_stack

  local profiles="bond-nodejs,metadata-nodejs,queue-spring-sqs,ui,watch"
  local services=(
    bond-movies-api-nodejs
    movie-metadata-api-nodejs
    review-updates-api-spring-sqs
    vanilla
    watch-reviews
  )
  echo "==> Starting default stack: ${profiles}"
  COMPOSE_PROFILES="$profiles" docker compose up --build -d --remove-orphans "${services[@]}"

  wait_for_http "bond-nodejs" "http://localhost:3001/v1/bond-movies" 60 2
  wait_for_http "metadata-nodejs" "http://localhost:3004/api/v1/movies/Skyfall" 60 2
  wait_for_http "queue-spring-sqs" "http://localhost:3011/" 60 2
  wait_for_http "ui" "http://localhost:3007/" 30 2

  echo "==> Running Bruno suites against default stack"
  (cd "$ROOT_DIR/e2e-tests" && npm run test:bond-movies:nodejs)
  (cd "$ROOT_DIR/e2e-tests" && npm run test:metadata:nodejs)
  (cd "$ROOT_DIR/e2e-tests" && npm run test:process-queue:spring-sqs)
}

cmd="${1:-}"
shift || true

case "$cmd" in
  build-spring)
    cmd_build_spring
    ;;
  check-nodejs)
    cmd_check_nodejs
    ;;
  e2e-bond-movies)
    cmd_e2e_bond_movies "${1:-}"
    ;;
  e2e-default-stack)
    cmd_e2e_default_stack
    ;;
  all)
    cmd_build_spring
    cmd_check_nodejs
    cmd_e2e_bond_movies bond-nodejs
    cmd_e2e_bond_movies bond-spring-dynamodb
    cmd_e2e_bond_movies bond-spring-postgresql
    cmd_e2e_default_stack
    ;;
  *)
    usage
    exit 1
    ;;
esac
