#!/usr/bin/env bash
# stop.sh — stop all messaging-app local dev processes

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

G='\033[0;32m'; Y='\033[1;33m'; R='\033[0;31m'; N='\033[0m'

ok()   { echo -e "${G}[stop]${N} $*"; }
warn() { echo -e "${Y}[stop]${N} $*"; }

stopped_any=false

kill_port() {
  local port=$1 label=$2
  local pids
  pids=$(lsof -ti tcp:"$port" 2>/dev/null || true)
  if [[ -n "$pids" ]]; then
    echo "$pids" | xargs kill -TERM 2>/dev/null || true
    ok "Stopped $label (port $port)"
    stopped_any=true
  fi
}

# Backend — Spring Boot, port set by start_local.sh (SERVER_PORT=8067)
kill_port 8067 "backend"

# Frontend — Vite, port set by start_local.sh
kill_port 5173 "frontend"

# Postgres — docker-compose db service (not a raw container name, since it's
# managed via docker-compose.yml, not `docker run`)
if docker compose -f "$SCRIPT_DIR/docker-compose.yml" ps --status running --services 2>/dev/null | grep -q '^db$'; then
  docker compose -f "$SCRIPT_DIR/docker-compose.yml" stop db >/dev/null 2>&1
  ok "Stopped Postgres (docker compose db service)"
  stopped_any=true
fi

if [[ "$stopped_any" == false ]]; then
  warn "Nothing was running."
fi
