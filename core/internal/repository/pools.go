package repository

import "github.com/jackc/pgx/v5/pgxpool"

type Pools struct {
	Write *pgxpool.Pool
	Read  *pgxpool.Pool
}
