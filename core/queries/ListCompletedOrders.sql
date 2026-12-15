-- name: ListCompletedOrders :many
select
	o.order_id,
	o.order_insdt,
	addr.address_name,
	o.order_total::bigint as order_total
from core.orders o
inner join core.address addr on addr.address_id = o.address_id
inner join core.account a on a.account_id = o.account_id
inner join bot.telegram_account ta on ta.account_id = a.account_id
where ta.telegram_userid = $1
and ta.telegram_deleted = false
and a.account_deleted = false
and o.order_status = 'completed'
order by o.order_insdt desc, o.order_id desc
limit 5;
