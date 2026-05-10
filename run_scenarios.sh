#!/usr/bin/env bash
# ============================================================
#  run_scenarios.sh  –  Run all benchmark scenarios
#
#  Prerequisites:
#    1. Server must already be running:
#         ./run_server.sh 9090
#    2. JAR must be built:
#         mvn package -DskipTests
#
#  Usage:
#    ./run_scenarios.sh [host] [port]
#    Default: host=127.0.0.1  port=9090
# ============================================================
set -euo pipefail

HOST=${1:-127.0.0.1}
PORT=${2:-9090}
JAR="$(dirname "$0")/target/network-lab.jar"
OUT_DIR="$(dirname "$0")/results"

mkdir -p "$OUT_DIR"

if [[ ! -f "$JAR" ]]; then
  echo "[scenarios] JAR not found – building…"
  (cd "$(dirname "$0")" && mvn -q package -DskipTests)
fi

run_client() {
  local label=$1 N=$2 M=$3 Q=$4 nodelay=$5
  local csv="$OUT_DIR/${label}.csv"
  echo ""
  echo "========================================================"
  echo " Scenario: $label"
  echo "   N=$N  M=$M  Q=$Q  tcpNoDelay=$nodelay"
  echo "   Output: $csv"
  echo "========================================================"
  java -cp "$JAR" lab.client.Client "$HOST" "$PORT" "$N" "$M" "$Q" "$nodelay" "$csv"
  echo "[scenarios] Finished $label"
}

# ── Scenario 1: Small arrays ──────────────────────────────────
run_client "scenario1_small_nodelay_true"  8    5000 25 true
run_client "scenario1_small_nodelay_false" 8    5000 25 false

# ── Scenario 2: Large arrays ──────────────────────────────────
run_client "scenario2_large_nodelay_true"  1024 5000 10 true
run_client "scenario2_large_nodelay_false" 1024 5000 10 false

# ── Scenario 3a: N=1, M=1024, Q=25 ───────────────────────────
run_client "scenario3a_N1_M1024_Q25"      1    1024  25 true

# ── Scenario 3b: N=64, M=512, Q=25 ───────────────────────────
run_client "scenario3b_N64_M512_Q25"      64   512   25 true

# ── Scenario 3c: N=256, M=2048, Q=1 ──────────────────────────
run_client "scenario3c_N256_M2048_Q1"     256  2048  1  true

echo ""
echo "All scenarios complete. CSV files are in: $OUT_DIR"
echo "Open results/ in Excel or LibreOffice Calc to plot the graphs."
