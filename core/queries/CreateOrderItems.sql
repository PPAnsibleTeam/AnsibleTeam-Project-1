-- name: CreateOrderItems :exec
INSERT INTO core.order_item (
    order_id,
    menu_id,
    item_qty,
    item_price
)
SELECT
    $1,
    unnest(sqlc.arg(menu_id)::bigint[]),
    unnest(sqlc.arg(item_qty)::integer[]),
    unnest(sqlc.arg(item_price)::bigint[]);
