#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
bash "${ROOT_DIR}/build.sh"

PORT="${PORT:-8080}"
BIND_HOST="${BIND_HOST:-0.0.0.0}"
WEB_ROOT="${WEB_ROOT:-${ROOT_DIR}/public}"
DATA_DIR="${DATA_DIR:-${ROOT_DIR}/data}"
RES_DIR="${RES_DIR:-${ROOT_DIR}/res}"

exec java -cp "${ROOT_DIR}/out/main" com.anwarcorp.server.Main \
  "${BIND_HOST}" "${PORT}" "${WEB_ROOT}" "${DATA_DIR}" "${RES_DIR}"

