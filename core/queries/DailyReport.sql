-- name: DailyReport :many
select
	addr.address_id,
	addr.address_name,
	count(o.order_id)::bigint as orders_count,
	coalesce(sum(o.order_total), 0)::bigint as revenue
from core.address addr
left join core.orders o on o.address_id = addr.address_id
and o.order_status = 'completed'
and o.order_insdt >= date_trunc('day', now())
and o.order_insdt < date_trunc('day', now()) + interval '1 day'
where exists (
	select 1
	from bot.telegram_account ta
	inner join core.account a on a.account_id = ta.account_id
	where ta.telegram_userid = $1
	and ta.telegram_deleted = false
	and a.account_deleted = false
	and a.account_role = 'admin'
)
group by addr.address_id, addr.address_name
order by addr.address_id;
