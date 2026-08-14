#!/usr/bin/env bash
# Starts backend + frontend together locally, outside Docker, for fast dev iteration.
# Ports are non-default because 8080/etc. are already taken on this machine.
set -e

BACKEND_PORT=8067
FRONTEND_PORT=5173

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

cleanup() {
  echo ""
  echo "Stopping backend (pid $BACKEND_PID) and frontend (pid $FRONTEND_PID)..."
  kill "$BACKEND_PID" "$FRONTEND_PID" 2>/dev/null
}
trap cleanup EXIT INT TERM

echo "Starting backend on port $BACKEND_PORT..."
# SERVER_PORT env var maps to server.port via Spring Boot's relaxed binding -- no config file edit needed
(cd "$SCRIPT_DIR/backend" && SERVER_PORT=$BACKEND_PORT mvn spring-boot:run) &
BACKEND_PID=$!

echo "Starting frontend on port $FRONTEND_PORT..."
(cd "$SCRIPT_DIR/frontend" && npm run dev -- --port $FRONTEND_PORT) &
FRONTEND_PID=$!

echo ""
echo "Backend:  http://localhost:$BACKEND_PORT"
echo "Frontend: http://localhost:$FRONTEND_PORT"
echo "Ctrl+C to stop both."

wait
