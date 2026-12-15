package repository

import (
	"context"
	"errors"
	"fmt"

	"fastorder/internal/entity"
	"fastorder/internal/sqlcgen"

	"github.com/jackc/pgx/v5"
)

type PaymentRepository struct {
	write *sqlcgen.Queries
}

func NewPaymentRepository(pools Pools) *PaymentRepository {
	return &PaymentRepository{
		write: sqlcgen.New(pools.Write),
	}
}

func (r *PaymentRepository) Complete(ctx context.Context, orderID int64) (int64, bool, error) {
	telegramID, err := r.write.CompleteOrder(ctx, orderID)
	if errors.Is(err, pgx.ErrNoRows) {
		return 0, false, nil
	}
	if err != nil {
		return 0, false, fmt.Errorf("complete order: %w", err)
	}

	return telegramID, true, nil
}

func (r *PaymentRepository) Details(ctx context.Context, orderID int64) ([]entity.OrderItem, error) {
	rows, err := r.write.OrderDetails(ctx, orderID)
	if err != nil {
		return nil, fmt.Errorf("order details: %w", err)
	}

	items := make([]entity.OrderItem, 0, len(rows))
	for _, row := range rows {
		items = append(items, entity.OrderItem{
			Name:  row.MenuName,
			Qty:   int64(row.ItemQty),
			Price: row.ItemPrice,
		})
	}

	return items, nil
}
