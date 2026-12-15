-- name: CompleteOrder :one
update core.orders o
set order_status = 'completed'
from bot.telegram_account ta
where o.order_id = $1
and o.account_id = ta.account_id
and o.order_status = 'link_ready'
and ta.telegram_deleted = false
returning ta.telegram_userid;
