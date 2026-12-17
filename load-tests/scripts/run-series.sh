#!/usr/bin/env bash
set -euo pipefail
root=$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)
cd "$root"
if ! docker version --format '{{.Server.Version}}' >/dev/null 2>&1; then
  docker_cli=/mnt/wsl/docker-desktop/cli-tools/usr/bin/docker
  if [[ -x "$docker_cli" ]]; then
    export PATH="$(dirname "$docker_cli"):$PATH"
  fi
fi
if ! docker version --format '{{.Server.Version}}' >/dev/null 2>&1; then
  echo 'Docker daemon is unavailable. Start Docker Desktop and enable WSL integration.' >&2
  exit 2
fi
mode=${1:---full}
if [[ "$mode" != --full && "$mode" != --smoke && "$mode" != --resume ]]; then
  echo 'Usage: load-tests/scripts/run-series.sh [--smoke|--full|--resume RESULTS_DIR]' >&2
  exit 2
fi
if [[ ! -f .env ]]; then echo 'Missing .env' >&2; exit 2; fi
set -a
# .env is a local, trusted shell-compatible configuration file.
source .env
set +a
for key in POSTGRES_PASSWORD MIGRATOR_PASSWORD BOT_PASSWORD REPLICATOR_PASSWORD; do
  if [[ -z "${!key:-}" ]]; then echo "Missing $key in .env" >&2; exit 2; fi
done
if [[ "$mode" == --resume ]]; then
  if [[ -z "${2:-}" || ! -f "$2/run-info.txt" || ! -f "$2/selection.txt" ]]; then
    echo 'Resume requires an existing results directory with run-info.txt and selection.txt' >&2
    exit 2
  fi
  result=$(realpath "$2")
  saved_project=$(sed -n 's/^project=//p' "$result/run-info.txt")
  if [[ -n "${COMPOSE_PROJECT_NAME:-}" && "$COMPOSE_PROJECT_NAME" != "$saved_project" ]]; then
    echo 'COMPOSE_PROJECT_NAME differs from saved project' >&2
    exit 2
  fi
  export COMPOSE_PROJECT_NAME=$saved_project
else
  export COMPOSE_PROJECT_NAME=${COMPOSE_PROJECT_NAME:-fastorder_load_$(date -u +%Y%m%d%H%M%S)_$$}
fi
if [[ ! "$COMPOSE_PROJECT_NAME" =~ ^fastorder_load_[a-zA-Z0-9_-]+$ ]]; then
  echo 'COMPOSE_PROJECT_NAME must start with fastorder_load_' >&2; exit 2
fi
compose=(docker compose -p "$COMPOSE_PROJECT_NAME" -f docker-compose.yaml -f load-tests/compose.load.override.yaml)
if [[ -n "$(docker ps -aq --filter "label=com.docker.compose.project=$COMPOSE_PROJECT_NAME")" ]]; then
  if [[ "$mode" == --resume ]]; then
    "${compose[@]}" down -v --remove-orphans > "$result/resume-cleanup-$(date -u +%Y%m%dT%H%M%SZ).log" 2>&1
  else
    echo "Project $COMPOSE_PROJECT_NAME already has containers; refusing to remove them" >&2
    exit 2
  fi
fi
"${compose[@]}" config --quiet
if [[ "$mode" == --resume ]]; then
  printf 'resumed_at=%s\nsource_base_commit=%s\n' "$(date -u +%Y-%m-%dT%H:%M:%SZ)" "$(git rev-parse HEAD)" >> "$result/resume-info.txt"
else
  run_id=$(date -u +%Y%m%dT%H%M%SZ)
  result="$root/load-tests/results/$run_id"
  mkdir -p "$result"
  printf 'project=%s\ncommit=%s\nmode=%s\n' \
    "$COMPOSE_PROJECT_NAME" "$(git rev-parse HEAD)" "$mode" > "$result/run-info.txt"
  docker version --format 'Docker client {{.Client.Version}}, server {{.Server.Version}}' >> "$result/run-info.txt"
  docker info --format 'Docker CPUs {{.NCPU}}, memory bytes {{.MemTotal}}' >> "$result/run-info.txt"
  { uname -a; nproc; free -h; } > "$result/host.txt"
fi
active_dir=
started=0
images_built=0
if [[ "$mode" == --resume ]]; then images_built=1; fi
cleanup() {
  if (( started )); then
    if [[ -n "$active_dir" ]]; then "${compose[@]}" logs --no-color > "$active_dir/compose.log" 2>&1 || true; fi
    "${compose[@]}" down -v --remove-orphans > "$result/cleanup-last.log" 2>&1 || true
  fi
}
trap cleanup EXIT
teardown() {
  "${compose[@]}" logs --no-color > "$active_dir/compose.log" 2>&1 || true
  "${compose[@]}" down -v --remove-orphans > "$active_dir/cleanup.log" 2>&1
  started=0
}
setup() {
  active_dir=$1
  mkdir -p "$active_dir"
  started=1
  if (( images_built )); then
    "${compose[@]}" up -d --no-build --pull never postgres-master postgres-replica haproxy db-migrate core payment-stub > "$active_dir/start.log" 2>&1
  else
    "${compose[@]}" up -d --build postgres-master postgres-replica haproxy db-migrate core payment-stub > "$active_dir/start.log" 2>&1
    images_built=1
  fi
  load-tests/scripts/seed-load-data.sh > "$active_dir/seed.log" 2>&1
  "${compose[@]}" exec -T core wget -qO- http://127.0.0.1:8080/health > "$active_dir/health.json"
  for service in postgres-master postgres-replica; do
    printf '[%s]\n' "$service" >> "$active_dir/pg-settings.txt"
    "${compose[@]}" exec -T -u postgres "$service" psql -XAt -d "${POSTGRES_DB:-fastorder}" -c 'show synchronous_commit; show hot_standby_feedback; show synchronous_standby_names;' >> "$active_dir/pg-settings.txt"
  done
}
run_k6() {
  local dir=$1 rate=$2 duration=$3 collect=$4
  mkdir -p "$dir"
  printf 'read_rate=%s\norder_rate=10\nreport_rate=1\nduration_seconds=%s\n' \
    "$rate" "$duration" > "$dir/profile.txt"
  local collector=0 rc=0
  if [[ "$collect" == yes ]]; then
    load-tests/scripts/collect-metrics.sh "$dir" "$((duration + 20))" > "$dir/collector.log" 2>&1 &
    collector=$!
  fi
  docker run --rm --user "$(id -u):$(id -g)" --network "${COMPOSE_PROJECT_NAME}_default" \
    -v "$root/load-tests/k6:/scripts:ro" -v "$dir:/out" \
    -e "READ_RATE=$rate" -e ORDER_RATE=10 -e REPORT_RATE=1 -e "DURATION=${duration}s" \
    grafana/k6:0.54.0 run --summary-export /out/summary.json --out csv=/out/samples.csv \
    /scripts/scenario.js > "$dir/k6.log" 2>&1 || rc=$?
  if (( collector > 0 )); then kill "$collector" 2>/dev/null || true; wait "$collector" 2>/dev/null || true; fi
  printf '%s\n' "$rc" > "$dir/k6-exit-code.txt"
  return "$rc"
}

if [[ "$mode" != --resume ]]; then
  pilot_root="$result/pilot"
  export LOAD_READ_PORT=15432
  setup "$pilot_root"
  run_k6 "$pilot_root/smoke" 5 10 no
  if [[ "$mode" == --smoke ]]; then teardown; echo "$result"; exit 0; fi

  best_rate=0
  best_gap=999999
  found=0
  for rate in 25 50 100 200 400 800; do
    dir="$pilot_root/rate-$rate"
    run_k6 "$dir" "$rate" "${PILOT_DURATION_SEC:-30}" yes
    cpu=$(python3 - "$dir/container-stats.csv" <<'PY'
import csv, statistics, sys
with open(sys.argv[1]) as f:
    rows = [float(r['cpu_pct'].rstrip('%')) / 2 for r in csv.DictReader(f)
            if '-postgres-master-' in r['container']]
print(round(statistics.median(rows), 2) if rows else 'nan')
PY
)
    printf '%s,%s\n' "$rate" "$cpu" >> "$pilot_root/cpu-vs-rate.csv"
    read -r gap acceptable < <(python3 - "$cpu" <<'PY'
import math, sys
x = float(sys.argv[1]); print(abs(x-70) if math.isfinite(x) else 999999, int(60 <= x <= 80))
PY
)
    if awk "BEGIN{exit !($gap < $best_gap)}"; then best_gap=$gap; best_rate=$rate; fi
    if [[ "$acceptable" == 1 ]]; then found=1; break; fi
  done
  if (( best_rate == 0 )); then echo 'No usable pilot CPU samples' >&2; exit 1; fi
  rates=( $(( best_rate / 2 )) "$best_rate" "$(( best_rate * 2 ))" )
  if (( rates[0] < 1 )); then rates[0]=1; fi
  printf 'chosen_center_rate=%s\nmaster_cpu_target_reached=%s\nrates=%s,%s,%s\n' \
    "$best_rate" "$found" "${rates[@]}" > "$result/selection.txt"
  teardown
else
  IFS=, read -r -a rates <<< "$(sed -n 's/^rates=//p' "$result/selection.txt")"
  if [[ "${#rates[@]}" != 3 ]]; then echo 'Invalid saved rate selection' >&2; exit 2; fi
fi

for rate in "${rates[@]}"; do
  for repeat in 1 2 3; do
    for read_mode in REPLICA MASTER; do
      dir="$result/rate-$rate/$read_mode-$repeat"
      if [[ "$mode" == --resume && -f "$dir/k6-exit-code.txt" && "$(cat "$dir/k6-exit-code.txt")" == 0 && -s "$dir/samples.csv" && -s "$dir/summary.json" ]]; then
        continue
      fi
      if [[ "$mode" == --resume && -d "$dir" ]]; then
        mv "$dir" "${dir}-interrupted-$(date -u +%Y%m%dT%H%M%SZ)"
      fi
      if [[ "$read_mode" == REPLICA ]]; then export LOAD_READ_PORT=15433; else export LOAD_READ_PORT=15432; fi
      setup "$dir"
      run_k6 "$dir/warmup" "$rate" "${WARMUP_DURATION_SEC:-120}" no
      run_k6 "$dir" "$rate" "${RUN_DURATION_SEC:-180}" yes
      teardown
    done
  done
done
if [[ ! -s "$result/analysis-image.txt" ]] || ! docker image inspect "$(cat "$result/analysis-image.txt")" >/dev/null 2>&1; then
  docker build -q -f load-tests/Dockerfile.analysis load-tests > "$result/analysis-image.txt"
fi
docker run --rm --user "$(id -u):$(id -g)" -e MPLCONFIGDIR=/tmp/matplotlib \
  -v "$root/load-tests:/work:ro" -v "$result:/results" \
  "$(cat "$result/analysis-image.txt")" /results > "$result/analysis.log" 2>&1
python3 load-tests/render-report.py "$result" "$result/report.md"
python3 load-tests/render-report.py "$result" "$root/docs/testing/load-report.md"
echo "$result"
