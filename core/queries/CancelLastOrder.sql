-- name: CancelLastOrder :one
with last_order as (
	select o.order_id
	from core.orders o
	inner join core.account a on a.account_id = o.account_id
	inner join bot.telegram_account ta on ta.account_id = a.account_id
	where ta.telegram_userid = $1
	and ta.telegram_deleted = false
	and a.account_deleted = false
	and o.order_status = 'link_ready'
	order by o.order_insdt desc, o.order_id desc
	limit 1
	for update of o
)
update core.orders o
set order_status = 'cancelled'
from last_order lo
where o.order_id = lo.order_id
returning o.order_id;
