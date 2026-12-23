#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
OUT_DIR="${ROOT_DIR}/out/main"

rm -rf "${OUT_DIR}"
mkdir -p "${OUT_DIR}"

javac -encoding UTF-8 -d "${OUT_DIR}" \
  "${ROOT_DIR}"/src/main/java/com/anwarcorp/server/*.java

echo "Compiled production classes to ${OUT_DIR}"

