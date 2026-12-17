#!/usr/bin/env bash
set -euo pipefail
: "${COMPOSE_PROJECT_NAME:?Set isolated COMPOSE_PROJECT_NAME}"
out=${1:?output directory required}
duration=${2:?duration seconds required}
root=$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)
cd "$root"
mkdir -p "$out/haproxy"
compose=(docker compose -p "$COMPOSE_PROJECT_NAME" -f docker-compose.yaml -f load-tests/compose.load.override.yaml)
db=${POSTGRES_DB:-fastorder}
printf 'timestamp,container,cpu_pct,memory_usage\n' > "$out/container-stats.csv"
printf 'timestamp,server,xact_commit,connections\n' > "$out/pg-stats.csv"
printf 'timestamp,replay_lag_seconds,replay_lsn\n' > "$out/replica-lag.csv"
ids=()
for service in postgres-master postgres-replica core haproxy; do
  ids+=("$("${compose[@]}" ps -q "$service")")
done
end=$((SECONDS + duration))
next_pg=0
while (( SECONDS < end )); do
  stamp=$(date -u +%Y-%m-%dT%H:%M:%SZ)
  docker stats --no-stream --format "${stamp},{{.Name}},{{.CPUPerc}},{{.MemUsage}}" "${ids[@]}" >> "$out/container-stats.csv" || true
  if (( SECONDS >= next_pg )); then
    for service in postgres-master postgres-replica; do
      value=$("${compose[@]}" exec -T -u postgres "$service" psql -XAt -F, -d "$db" -c "select xact_commit, (select count(*) from pg_stat_activity where datname = current_database()) from pg_stat_database where datname = current_database()" 2>> "$out/collector-errors.log") || value=','
      printf '%s,%s,%s\n' "$stamp" "$service" "$value" >> "$out/pg-stats.csv"
    done
    lag=$("${compose[@]}" exec -T -u postgres postgres-replica psql -XAt -F, -d "$db" -c "select coalesce(extract(epoch from now() - pg_last_xact_replay_timestamp())::text, ''), coalesce(pg_last_wal_replay_lsn()::text, '')" 2>> "$out/collector-errors.log") || lag=','
    printf '%s,%s\n' "$stamp" "$lag" >> "$out/replica-lag.csv"
    "${compose[@]}" exec -T haproxy wget -qO- 'http://127.0.0.1:8404/stats;csv' > "$out/haproxy/${stamp//:/-}.csv" 2>> "$out/collector-errors.log" || true
    next_pg=$((SECONDS + 5))
  fi
  sleep 1
done
