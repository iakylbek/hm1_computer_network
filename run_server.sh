#!/usr/bin/env bash
# ============================================================
#  run_server.sh  –  Start the TCP server
#  Usage:  ./run_server.sh [port]          (default port 9090)
# ============================================================
set -euo pipefail

PORT=${1:-9090}
JAR="$(dirname "$0")/target/network-lab.jar"

if [[ ! -f "$JAR" ]]; then
  echo "[run_server] JAR not found. Building first…"
  (cd "$(dirname "$0")" && mvn -q package -DskipTests)
fi

echo "[run_server] Starting server on port $PORT …"
java -cp "$JAR" lab.server.Server "$PORT"
