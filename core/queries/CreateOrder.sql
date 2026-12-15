-- name: CreateOrder :one
insert into core.orders (
    account_id,
    address_id,
    order_status,
    order_total
) values (
    $1,
    $2,
    'link_ready',
    sqlc.arg(order_total)::bigint
)
returning order_id;
