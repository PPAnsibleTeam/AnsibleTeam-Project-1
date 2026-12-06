package repository

import (
	"context"
	"errors"
	"fmt"
	"strconv"

	"fastorder/internal/entity"
	"fastorder/internal/sqlcgen"

	"github.com/jackc/pgx/v5"
	"github.com/jackc/pgx/v5/pgxpool"
)

type OrderRepository struct {
	write *pgxpool.Pool
	read  *sqlcgen.Queries
}

func NewOrderRepository(pools Pools) *OrderRepository {
	return &OrderRepository{
		write: pools.Write,
		read:  sqlcgen.New(pools.Read),
	}
}

func (r *OrderRepository) Create(ctx context.Context, telegramID int64, order entity.Order) (int64, error) {
	var orderID int64

	err := pgx.BeginFunc(ctx, r.write, func(tx pgx.Tx) error {
		q := sqlcgen.New(tx)

		accountID, err := getOrCreateAccount(ctx, q, telegramID)
		if err != nil {
			return err
		}

		orderID, err = q.CreateOrder(ctx, sqlcgen.CreateOrderParams{
			AccountID:  accountID,
			AddressID:  order.Address.ID,
			OrderTotal: order.Total,
		})
		if err != nil {
			return fmt.Errorf("create order: %w", err)
		}

		params := sqlcgen.CreateOrderItemsParams{
			OrderID:   orderID,
			MenuID:    make([]int64, 0, len(order.Positions)),
			ItemQty:   make([]int32, 0, len(order.Positions)),
			ItemPrice: make([]int64, 0, len(order.Positions)),
		}
		for _, item := range order.Positions {
			params.MenuID = append(params.MenuID, item.MenuItemID)
			params.ItemQty = append(params.ItemQty, int32(item.Qty))
			params.ItemPrice = append(params.ItemPrice, item.Price)
		}

		if err := q.CreateOrderItems(ctx, params); err != nil {
			return fmt.Errorf("create order items: %w", err)
		}

		return nil
	})
	if err != nil {
		return 0, err
	}

	return orderID, nil
}

func (r *OrderRepository) ListCompleted(ctx context.Context, telegramID int64) ([]entity.Order, error) {
	rows, err := r.read.ListCompletedOrders(ctx, telegramID)
	if err != nil {
		return nil, fmt.Errorf("list completed orders: %w", err)
	}

	orders := make([]entity.Order, 0, len(rows))
	for _, row := range rows {
		orders = append(orders, entity.Order{
			ID:        row.OrderID,
			Status:    entity.OrderStatusCompleted,
			Address:   entity.Address{Name: row.AddressName},
			Total:     row.OrderTotal,
			CreatedAt: row.OrderInsdt.Time,
		})
	}

	return orders, nil
}

func (r *OrderRepository) CancelLast(ctx context.Context, telegramID int64) (bool, error) {
	_, err := sqlcgen.New(r.write).CancelLastOrder(ctx, telegramID)
	if errors.Is(err, pgx.ErrNoRows) {
		return false, nil
	}
	if err != nil {
		return false, fmt.Errorf("cancel last order: %w", err)
	}

	return true, nil
}

func getOrCreateAccount(ctx context.Context, q *sqlcgen.Queries, telegramID int64) (int64, error) {
	account, err := q.GetAccountByTelegramID(ctx, telegramID)
	if err == nil {
		return account.AccountID, nil
	}
	if !errors.Is(err, pgx.ErrNoRows) {
		return 0, fmt.Errorf("get account: %w", err)
	}

	accountID, err := q.CreateAccount(ctx, "tg_"+strconv.FormatInt(telegramID, 10))
	if err != nil {
		return 0, fmt.Errorf("create account: %w", err)
	}

	_, err = q.CreateTelegramAccount(ctx, sqlcgen.CreateTelegramAccountParams{
		AccountID:      accountID,
		TelegramUserid: telegramID,
	})
	if err != nil {
		return 0, fmt.Errorf("create telegram account: %w", err)
	}

	return accountID, nil
}
