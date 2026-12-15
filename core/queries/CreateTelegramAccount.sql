-- name: CreateTelegramAccount :one
insert into bot.telegram_account (
    account_id,
    telegram_userid
) values (
    $1,
    $2
)
returning telegram_account_id;
