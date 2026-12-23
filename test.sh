#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
MAIN_OUT="${ROOT_DIR}/out/main"
TEST_OUT="${ROOT_DIR}/out/test"

bash "${ROOT_DIR}/build.sh"
rm -rf "${TEST_OUT}"
mkdir -p "${TEST_OUT}"

javac -encoding UTF-8 -cp "${MAIN_OUT}" -d "${TEST_OUT}" \
  "${ROOT_DIR}"/src/test/java/com/anwarcorp/server/*.java

cd "${ROOT_DIR}"
java -cp "${MAIN_OUT}:${TEST_OUT}" com.anwarcorp.server.ServerTest

