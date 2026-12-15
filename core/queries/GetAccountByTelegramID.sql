-- name: GetAccountByTelegramID :one
select
	a.account_id,
	a.account_role
from bot.telegram_account ta
inner join core.account a on a.account_id = ta.account_id
where ta.telegram_deleted = false
and a.account_deleted = false
and ta.telegram_userid = $1;
