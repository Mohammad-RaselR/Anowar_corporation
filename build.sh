#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
OUT_DIR="${ROOT_DIR}/out/main"

rm -rf "${OUT_DIR}"
mkdir -p "${OUT_DIR}"

if [[ -d "${ROOT_DIR}/res" ]]; then
  mkdir -p "${ROOT_DIR}/public/res"
  for page in privacy.html term_conditions.html; do
    if [[ -f "${ROOT_DIR}/res/${page}" ]]; then
      cp "${ROOT_DIR}/res/${page}" "${ROOT_DIR}/public/res/${page}"
      sed 's#\.\./#./#g' "${ROOT_DIR}/res/${page}" > "${ROOT_DIR}/public/${page}"
    fi
  done
fi

javac -encoding UTF-8 -d "${OUT_DIR}" \
  "${ROOT_DIR}"/src/main/java/com/anwarcorp/server/*.java

echo "Compiled production classes to ${OUT_DIR}"
