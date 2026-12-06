package service

import (
	"context"
	"errors"
	"fmt"
	"log/slog"

	"fastorder/internal/client"
	"fastorder/internal/entity"
	"fastorder/internal/repository"
)

var ErrInvalidOrder = errors.New("invalid order")

type OrderService struct {
	orders  *repository.OrderRepository
	menu    *repository.MenuRepository
	payment *client.PaymentClient
}

func NewOrderService(
	orders *repository.OrderRepository,
	menu *repository.MenuRepository,
	payment *client.PaymentClient,
) *OrderService {
	return &OrderService{
		orders:  orders,
		menu:    menu,
		payment: payment,
	}
}

func (s *OrderService) Create(ctx context.Context, telegramID, addressID int64, items []entity.OrderItem) (entity.Order, string, error) {
	menu, err := s.menu.List(ctx)
	if err != nil {
		return entity.Order{}, "", err
	}
	prices := make(map[int64]int64, len(menu))
	for _, m := range menu {
		prices[m.ID] = m.Price
	}

	positions := make([]entity.OrderItem, 0, len(items))
	var total int64
	for _, item := range items {
		price, ok := prices[item.MenuItemID]
		if !ok {
			return entity.Order{}, "", fmt.Errorf("%w: unknown position %d", ErrInvalidOrder, item.MenuItemID)
		}
		item.Price = price
		total += price * item.Qty
		positions = append(positions, item)
	}

	order := entity.Order{
		Status:    entity.OrderStatusLinkReady,
		Address:   entity.Address{ID: addressID},
		Positions: positions,
		Total:     total,
	}

	order.ID, err = s.orders.Create(ctx, telegramID, order)
	if err != nil {
		return entity.Order{}, "", err
	}

	go func() {
		if err := s.payment.CreatePayment(context.Background(), order.ID, order.Total); err != nil {
			slog.Error("create payment", "order_id", order.ID, "error", err)
		}
	}()

	return order, s.payment.PayURL(order.ID), nil
}

func (s *OrderService) ListCompleted(ctx context.Context, telegramID int64) ([]entity.Order, error) {
	return s.orders.ListCompleted(ctx, telegramID)
}

func (s *OrderService) CancelLast(ctx context.Context, telegramID int64) (bool, error) {
	return s.orders.CancelLast(ctx, telegramID)
}
