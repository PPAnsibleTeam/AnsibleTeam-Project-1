#!/usr/bin/env bash
set -euo pipefail

MIGRATIONS_DIR="${1:-/migrations}"

mapfile -t files < <(find "$MIGRATIONS_DIR" -maxdepth 1 -type f -name '*.sql' | LC_ALL=C sort)

for file in "${files[@]}"; do
  echo "[RUN] $(basename "$file")"
  psql -v ON_ERROR_STOP=1 -q -f "$file"
done

echo "[DONE] Все миграции выполнены."

if [ -d /dump ] && [ -w /dump ]; then
  echo "[DUMP] Обновление /dump/schema.sql..."
  pg_dump \
    --schema-only \
    --no-owner \
    --no-privileges \
    --no-comments \
    --exclude-schema=log \
    | sed '/^\\/d' > /tmp/schema.sql
  cp /tmp/schema.sql /dump/schema.sql
  chmod 666 /dump/schema.sql
  rm -f /tmp/schema.sql
  echo "[DONE] DDL-дамп сохранён в /dump/schema.sql."
fi
