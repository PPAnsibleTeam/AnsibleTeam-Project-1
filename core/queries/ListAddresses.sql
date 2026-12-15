-- name: ListAddresses :many
SELECT
    address_id,
    address_name
FROM core.address
WHERE address_deleted = false
ORDER BY address_id ASC;
