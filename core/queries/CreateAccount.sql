-- name: CreateAccount :one
insert into core.account (
    account_login
) values (
    $1
)
returning account_id;
