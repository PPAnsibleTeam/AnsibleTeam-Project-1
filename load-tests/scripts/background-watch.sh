#!/usr/bin/env bash
set -u
root=$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)
cd "$root"
result=$(realpath "${1:?results directory required}")
initial_pid=${2:?running series PID required}
log="$result/background-watch.log"

# Docker Desktop's Linux CLI remains usable if the Windows shim is first in PATH.
if [[ -x /mnt/wsl/docker-desktop/cli-tools/usr/bin/docker ]]; then
  export PATH="/mnt/wsl/docker-desktop/cli-tools/usr/bin:$PATH"
fi

complete() {
  [[ -s "$result/comparison.csv" && -s "$result/runs.csv" && -s "$result/analysis.log" ]]
}

printf '%s Waiting for current series PID %s\n' "$(date -u +%FT%TZ)" "$initial_pid" >> "$log"
while kill -0 "$initial_pid" 2>/dev/null; do
  sleep 30
done

if complete; then
  printf '%s Series complete\n' "$(date -u +%FT%TZ)" >> "$log"
  exit 0
fi

for attempt in 1 2 3; do
  printf '%s Resume attempt %s\n' "$(date -u +%FT%TZ)" "$attempt" >> "$log"
  if load-tests/scripts/run-series.sh --resume "$result" >> "$log" 2>&1 && complete; then
    printf '%s Series complete\n' "$(date -u +%FT%TZ)" >> "$log"
    exit 0
  fi
  sleep 30
done

printf '%s Series stopped after three resume attempts\n' "$(date -u +%FT%TZ)" >> "$log"
exit 1
