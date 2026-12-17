#!/usr/bin/env bash
set -euo pipefail
: "${COMPOSE_PROJECT_NAME:?Set isolated COMPOSE_PROJECT_NAME}"
root=$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)
cd "$root"
compose=(docker compose -p "$COMPOSE_PROJECT_NAME" -f docker-compose.yaml -f load-tests/compose.load.override.yaml)
db=${POSTGRES_DB:-fastorder}

"${compose[@]}" exec -T -u postgres postgres-master psql -X -v ON_ERROR_STOP=1 -d "$db" <<'SQL'
begin;
insert into core.account(account_id, account_login)
select 100000 + g, 'load_' || g from generate_series(0,9999) g;
insert into bot.telegram_account(account_id, telegram_userid)
select 100000 + g, 700000000 + g from generate_series(0,9999) g;
insert into core.account(account_id, account_login, account_role)
values (199999, 'load_admin', 'admin');
insert into bot.telegram_account(account_id, telegram_userid)
values (199999, 799999999);
select setval(pg_get_serial_sequence('core.account','account_id'),
  greatest((select max(account_id) from core.account), 199999), true);

create temporary table load_ids(g integer primary key, order_id bigint);
with rows as (
  insert into core.orders(account_id, address_id, order_status, order_total, order_comment)
  select 100000 + (g % 10000), (select min(address_id) from core.address),
    'completed', (select min(menu_price) from core.menu), 'load_' || g
  from generate_series(0, 499999) g
  returning order_id, order_comment
)
insert into load_ids(g, order_id)
select substring(order_comment from 6)::integer, order_id from rows;
insert into core.order_item(order_id, menu_id, item_qty, item_price)
select order_id, (select min(menu_id) from core.menu), 1,
  (select min(menu_price) from core.menu) from load_ids;
commit;
analyze core.account;
analyze bot.telegram_account;
analyze core.orders;
analyze core.order_item;
select count(*) as load_users from bot.telegram_account where telegram_userid between 700000000 and 700009999;
select count(*) as load_orders from core.orders where order_comment like 'load_%';
select pg_current_wal_lsn() as master_lsn;
SQL

target=$("${compose[@]}" exec -T -u postgres postgres-master psql -XAt -d "$db" -c 'select pg_current_wal_lsn()' | tr -d '\r')
echo "Waiting for replica to replay $target"
for _ in $(seq 1 120); do
  replay=$("${compose[@]}" exec -T -u postgres postgres-replica psql -XAt -d "$db" -c 'select pg_last_wal_replay_lsn()' | tr -d '\r')
  caught=$("${compose[@]}" exec -T -u postgres postgres-master psql -XAt -d "$db" -c "select '$replay'::pg_lsn >= '$target'::pg_lsn" | tr -d '\r')
  if [[ "$caught" == t ]]; then
    echo "Replica replay LSN $replay >= master target $target"
    exit 0
  fi
  sleep 5
done
echo 'Replica did not catch up within 10 minutes' >&2
exit 1
