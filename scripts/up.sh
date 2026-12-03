#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

if [[ ! -f .env ]]; then
  echo "No .env found — copying .env.example to .env (review secrets before production use)"
  cp .env.example .env
fi

docker compose up --build -d "$@"
echo "Waiting for gateway health..."
GATEWAY_PORT="$(grep -E '^GATEWAY_PORT=' .env | cut -d= -f2- || echo 8080)"
FRONTEND_PORT="$(grep -E '^FRONTEND_PORT=' .env | cut -d= -f2- || echo 3000)"
GATEWAY_PORT="${GATEWAY_PORT:-8080}"
FRONTEND_PORT="${FRONTEND_PORT:-3000}"

for i in $(seq 1 60); do
  if curl -fsS "http://127.0.0.1:${GATEWAY_PORT}/actuator/health" >/dev/null 2>&1; then
    echo "AutoInspect is UP: frontend=http://localhost:${FRONTEND_PORT} gateway=http://localhost:${GATEWAY_PORT}"
    exit 0
  fi
  sleep 2
done

echo "Warning: gateway did not become healthy within 120s; check 'docker compose ps' and 'docker compose logs'" >&2
exit 1

