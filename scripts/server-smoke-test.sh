#!/usr/bin/env bash
set -euo pipefail

PLATFORM="${1:-fabric}"
case "$PLATFORM" in
  fabric|neoforge) ;;
  *) echo "usage: bash scripts/server-smoke-test.sh [fabric|neoforge]" >&2; exit 2 ;;
esac

RUN_DIR="$PLATFORM/run"
WORLD_NAME="pehkui_smoke_test"
LOG_FILE="${TMPDIR:-/tmp}/pehkui-smoke-${PLATFORM}.log"
READY_FILE="$(mktemp -u)"
GRADLE_PID=""

cleanup() {
  rm -f "$READY_FILE"
  if [[ -n "$GRADLE_PID" ]] && kill -0 "$GRADLE_PID" 2>/dev/null; then
    kill "$GRADLE_PID" 2>/dev/null || true
    sleep 1
    kill -9 "$GRADLE_PID" 2>/dev/null || true
  fi
}
trap cleanup EXIT

mkdir -p "$RUN_DIR"
rm -rf "$RUN_DIR/$WORLD_NAME"
printf 'eula=true\n' > "$RUN_DIR/eula.txt"
cat > "$RUN_DIR/server.properties" <<'EOF'
online-mode=false
level-name=pehkui_smoke_test
level-type=minecraft:flat
spawn-protection=0
max-players=1
enable-rcon=false
EOF

strip_log() {
  sed 's/\x1b\[[0-9;]*[a-zA-Z]//g' "$LOG_FILE" | tr -d '\r'
}

wait_log() {
  local needle="$1" timeout="$2" i
  for ((i = 0; i < timeout; i++)); do
    if [[ -f "$LOG_FILE" ]] && strip_log | awk -v needle="$needle" 'index($0, needle) { found = 1 } END { exit(found ? 0 : 1) }'; then
      return 0
    fi
    if [[ -n "$GRADLE_PID" ]] && ! kill -0 "$GRADLE_PID" 2>/dev/null; then
      return 1
    fi
    sleep 1
  done
  return 1
}

fail() {
  echo "$1" >&2
  if [[ -f "$LOG_FILE" ]]; then
    strip_log | tail -100 >&2
  fi
  exit 1
}

TYPES=(walking_speed swimming_speed lava_swimming_speed pickup_range knockback_resistance hunger_drain armor water_visibility lava_visibility sneaking_eye_height)
SEL="@e[type=minecraft:zombie,limit=1]"
EXEC="execute in minecraft:overworld positioned 0 150 0 run"

: > "$LOG_FILE"
(
  for ((i = 0; i < 240; i++)); do
    [[ -f "$READY_FILE" ]] && break
    sleep 1
  done
  echo "forceload add 0 0"
  sleep 1
  echo "$EXEC summon minecraft:zombie ~ ~ ~ {NoAI:1b,NoGravity:1b}"
  sleep 2
  for type in "${TYPES[@]}"; do
    echo "$EXEC scale set pehkui:$type 2 $SEL"
    sleep 0.5
  done
  sleep 2
  for type in "${TYPES[@]}"; do
    echo "$EXEC scale get pehkui:$type $SEL"
    sleep 0.5
  done
  sleep 2
  echo "stop"
  sleep 2
) | ./gradlew ":$PLATFORM:runServer" --console=plain --no-daemon > "$LOG_FILE" 2>&1 &
GRADLE_PID=$!

if ! wait_log "Done (" 180; then
  fail "server did not start"
fi
touch "$READY_FILE"

if ! wait_log "Stopping server" 60; then
  fail "server did not stop"
fi
sleep 2

CLEAN_LOG="$(strip_log)"
printf '%s\n' "$CLEAN_LOG" | awk '/Done \(|Summoned|Scale:|No entity|Unable to summon|unexpected error|Stopping server|All dimensions/ { print }'

SCALE_TWOS="$(printf '%s\n' "$CLEAN_LOG" | awk '/Scale: 2([^0-9.]|$)/ { c++ } END { print c + 0 }')"
SUMMONED="$(printf '%s\n' "$CLEAN_LOG" | awk '/Summoned new Zombie/ { c++ } END { print c + 0 }')"
NO_ENTITY="$(printf '%s\n' "$CLEAN_LOG" | awk '/No entity was found|Unable to summon|unexpected error/ { c++ } END { print c + 0 }')"

if [[ "$SCALE_TWOS" -ne 10 || "$SUMMONED" -lt 1 || "$NO_ENTITY" -ne 0 ]]; then
  fail "server smoke test FAILED ($PLATFORM): scale2=$SCALE_TWOS/10 summoned=$SUMMONED errors=$NO_ENTITY"
fi

echo "server smoke test OK ($PLATFORM): 10/10 scale types"
