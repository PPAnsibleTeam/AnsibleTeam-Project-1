#!/bin/bash
set -euo pipefail

PGDATA="${PGDATA:-/var/lib/postgresql/data}"
ROLE="${PG_ROLE:-primary}"

if [ "$ROLE" = "replica" ]; then
  if [ -z "$(ls -A "$PGDATA" 2>/dev/null)" ]; then
    until pg_isready -h "${POSTGRES_MASTER_HOST:-postgres-master}" -p 5432 -U "${POSTGRES_USER:-postgres}" >/dev/null 2>&1; do
      sleep 2
    done

    export PGPASSWORD="${REPLICATOR_PASSWORD:?Set REPLICATOR_PASSWORD}"
    pg_basebackup \
      -h "${POSTGRES_MASTER_HOST:-postgres-master}" \
      -p 5432 \
      -U "${REPLICATOR_USER:-replicator}" \
      -D "$PGDATA" \
      -Fp -Xs -P -R
    unset PGPASSWORD

    chown -R postgres:postgres "$PGDATA"
    chmod 700 "$PGDATA"
  fi

  exec su -s /bin/bash postgres -c "exec postgres -D '$PGDATA' -c hba_file=/etc/postgresql/pg_hba.conf -c hot_standby=on"
else
  exec docker-entrypoint.sh postgres \
    -c hba_file=/etc/postgresql/pg_hba.conf \
    -c wal_level=replica \
    -c max_wal_senders=5 \
    -c wal_keep_size=256MB
fi
