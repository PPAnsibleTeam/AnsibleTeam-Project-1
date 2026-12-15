package repository

import (
	"context"
	"errors"
	"fmt"

	"fastorder/internal/entity"
	"fastorder/internal/sqlcgen"

	"github.com/jackc/pgx/v5"
)

type ReportRepository struct {
	read *sqlcgen.Queries
}

func NewReportRepository(pools Pools) *ReportRepository {
	return &ReportRepository{read: sqlcgen.New(pools.Read)}
}

func (r *ReportRepository) IsAdmin(ctx context.Context, telegramID int64) (bool, error) {
	account, err := r.read.GetAccountByTelegramID(ctx, telegramID)
	if errors.Is(err, pgx.ErrNoRows) {
		return false, nil
	}
	if err != nil {
		return false, fmt.Errorf("get account by telegram ID: %w", err)
	}

	return account.AccountRole == "admin", nil
}

func (r *ReportRepository) DailyStats(ctx context.Context, telegramID int64) ([]entity.AddressStats, error) {
	rows, err := r.read.DailyReport(ctx, telegramID)
	if err != nil {
		return nil, fmt.Errorf("get daily report: %w", err)
	}

	stats := make([]entity.AddressStats, 0, len(rows))
	for _, row := range rows {
		stats = append(stats, entity.AddressStats{
			Address:     entity.Address{ID: row.AddressID, Name: row.AddressName},
			OrdersCount: row.OrdersCount,
			Revenue:     row.Revenue,
		})
	}

	return stats, nil
}
