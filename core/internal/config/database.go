package config

import (
	"context"
	"fmt"
	"log/slog"
	"time"

	"github.com/jackc/pgx/v5/pgxpool"
)

const (
	pingAttempts = 10
	pingTimeout  = 2 * time.Second
	pingInterval = 2 * time.Second
)

func ConnectDatabase(ctx context.Context, name, dsn string) (*pgxpool.Pool, error) {
	poolCfg, err := pgxpool.ParseConfig(dsn)
	if err != nil {
		return nil, fmt.Errorf("parse %s dsn: %w", name, err)
	}

	pool, err := pgxpool.NewWithConfig(ctx, poolCfg)
	if err != nil {
		return nil, fmt.Errorf("create %s pool: %w", name, err)
	}

	for attempt := 1; attempt <= pingAttempts; attempt++ {
		pingCtx, cancel := context.WithTimeout(ctx, pingTimeout)
		err = pool.Ping(pingCtx)
		cancel()
		if err == nil {
			slog.Info("database connected", "pool", name)
			return pool, nil
		}

		slog.Warn("database not ready", "pool", name, "attempt", attempt, "of", pingAttempts, "error", err)
		if attempt < pingAttempts {
			time.Sleep(pingInterval)
		}
	}

	pool.Close()
	return nil, fmt.Errorf("ping %s database: %w", name, err)
}
