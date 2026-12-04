#!/usr/bin/env bash
set -Eeuo pipefail

if [[ $# -ne 1 ]]; then
  echo "Usage: $0 /path/to/ChristmasFeatures-1.21.10.jar" >&2
  exit 2
fi

PLUGIN_JAR="$(realpath "$1")"
if [[ ! -f "$PLUGIN_JAR" ]]; then
  echo "Plugin JAR not found: $PLUGIN_JAR" >&2
  exit 2
fi

WORK_DIR="$(mktemp -d)"
SERVER_DIR="$WORK_DIR/server"
mkdir -p "$SERVER_DIR/plugins"

cleanup() {
  if [[ -n "${SERVER_PID:-}" ]] && kill -0 "$SERVER_PID" 2>/dev/null; then
    kill -TERM "$SERVER_PID" 2>/dev/null || true
    for _ in $(seq 1 10); do
      kill -0 "$SERVER_PID" 2>/dev/null || break
      sleep 1
    done
    kill -KILL "$SERVER_PID" 2>/dev/null || true
    wait "$SERVER_PID" 2>/dev/null || true
  fi
  rm -rf "$WORK_DIR"
}
trap cleanup EXIT

USER_AGENT="ChristmasFeatures-CI/1.0 (https://github.com/Admiral456/Christmas-Features)"
BUILDS_JSON="$WORK_DIR/paper-builds.json"

echo "Resolving the latest stable Paper 1.21.10 build..."
curl --fail --silent --show-error --location \
  --connect-timeout 15 --max-time 60 --retry 2 --retry-delay 3 \
  --user-agent "$USER_AGENT" \
  "https://fill.papermc.io/v3/projects/paper/versions/1.21.10/builds" \
  --output "$BUILDS_JSON"

PAPER_URL="$(python3 - "$BUILDS_JSON" <<'PY'
import json
import sys

with open(sys.argv[1], encoding="utf-8") as file:
    builds = json.load(file)

stable = [
    build for build in builds
    if isinstance(build, dict)
    and build.get("channel") == "STABLE"
    and isinstance(build.get("downloads"), dict)
    and isinstance(build["downloads"].get("server:default"), dict)
    and build["downloads"]["server:default"].get("url")
]
if not stable:
    raise SystemExit("PaperMC returned no stable Paper 1.21.10 server build.")

build = max(stable, key=lambda item: int(item.get("id", 0)))
print(build["downloads"]["server:default"]["url"])
PY
)"

echo "Downloading Paper 1.21.10 server..."
curl --fail --silent --show-error --location \
  --connect-timeout 15 --max-time 180 --retry 2 --retry-delay 3 \
  --user-agent "$USER_AGENT" \
  "$PAPER_URL" \
  --output "$SERVER_DIR/paper.jar"

cp "$PLUGIN_JAR" "$SERVER_DIR/plugins/ChristmasFeatures-1.21.10.jar"
printf 'eula=true\n' > "$SERVER_DIR/eula.txt"
cat > "$SERVER_DIR/server.properties" <<'PROPERTIES'
server-port=25575
server-ip=127.0.0.1
online-mode=false
max-players=2
view-distance=4
simulation-distance=3
spawn-protection=0
enable-rcon=false
PROPERTIES

echo "Starting a clean Paper server with ChristmasFeatures and no optional plugins..."
cd "$SERVER_DIR"
java -Xms1G -Xmx2G -jar paper.jar --nogui > "$SERVER_DIR/console.log" 2>&1 &
SERVER_PID=$!
cd - >/dev/null

READY=0
for _ in $(seq 1 120); do
  if [[ -f "$SERVER_DIR/logs/latest.log" ]] \
      && grep -Fq "Done (" "$SERVER_DIR/logs/latest.log"; then
    READY=1
    break
  fi
  if ! kill -0 "$SERVER_PID" 2>/dev/null; then
    echo "Paper exited before startup completed." >&2
    cat "$SERVER_DIR/console.log" >&2
    exit 1
  fi
  sleep 1
done

if [[ "$READY" -ne 1 ]]; then
  echo "Paper did not finish starting within 120 seconds." >&2
  tail -n 160 "$SERVER_DIR/console.log" >&2 || true
  exit 1
fi

LOG="$SERVER_DIR/logs/latest.log"
if [[ ! -f "$LOG" ]]; then
  LOG="$SERVER_DIR/console.log"
fi
if ! grep -Fq "Plugin Christmas Features byl úspěšně spuštěn pro Paper/Purpur 1.21.10." "$LOG"; then
  echo "Plugin Christmas Features nepotvrdil úspěšné spuštění." >&2
  tail -n 160 "$LOG" >&2
  exit 1
fi

if ! grep -Fq "Trvalé sněžení je zapnuté ve všech světech Overworldu." "$LOG"; then
  echo "Global snowfall manager did not start." >&2
  tail -n 160 "$LOG" >&2
  exit 1
fi

if grep -Eiq \
  "Error occurred while enabling ChristmasFeatures|Could not load.*ChristmasFeatures|NoClassDefFoundError.*ChristmasFeatures|UnsupportedClassVersionError" \
  "$LOG"; then
  echo "ChristmasFeatures startup logged a linkage or enable error." >&2
  tail -n 160 "$LOG" >&2
  exit 1
fi

echo "PASS: Paper 1.21.10 reached Done and ChristmasFeatures enabled without optional plugins."
grep -E "ChristmasFeatures|ChatGames načteny|Done \(" "$LOG" | tail -n 30 || true

# Stop cleanly, but do not let an unresponsive JVM hang the CI job.
kill -INT "$SERVER_PID" 2>/dev/null || true
for _ in $(seq 1 30); do
  kill -0 "$SERVER_PID" 2>/dev/null || break
  sleep 1
done
if kill -0 "$SERVER_PID" 2>/dev/null; then
  kill -TERM "$SERVER_PID" 2>/dev/null || true
  sleep 5
fi
if kill -0 "$SERVER_PID" 2>/dev/null; then
  kill -KILL "$SERVER_PID" 2>/dev/null || true
fi
wait "$SERVER_PID" 2>/dev/null || true
SERVER_PID=""
