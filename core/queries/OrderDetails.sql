-- name: OrderDetails :many
select
    m.menu_name,
    oi.item_qty,
    oi.item_price::bigint as item_price
from core.order_item oi
inner join core.menu m on m.menu_id = oi.menu_id
where oi.order_id = $1
order by oi.order_item_id;
