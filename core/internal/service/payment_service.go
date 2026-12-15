package service

import (
	"context"
	"fmt"
	"log/slog"
	"strings"

	"fastorder/internal/client"
	"fastorder/internal/entity"
	"fastorder/internal/repository"
)

type PaymentService struct {
	payments *repository.PaymentRepository
	bot      *client.BotClient
}

func NewPaymentService(payments *repository.PaymentRepository, bot *client.BotClient) *PaymentService {
	return &PaymentService{
		payments: payments,
		bot:      bot,
	}
}

func (s *PaymentService) Confirm(ctx context.Context, orderID int64) error {
	telegramID, ok, err := s.payments.Complete(ctx, orderID)
	if err != nil {
		return err
	}
	if !ok {
		return nil
	}

	go s.sendBill(orderID, telegramID)

	return nil
}

func (s *PaymentService) sendBill(orderID, telegramID int64) {
	ctx := context.Background()

	items, err := s.payments.Details(ctx, orderID)
	if err != nil {
		slog.Error("get bill details", "order_id", orderID, "error", err)
		return
	}

	if err := s.bot.SendBill(ctx, telegramID, formatBill(orderID, items)); err != nil {
		slog.Error("send bill", "order_id", orderID, "error", err)
	}
}

func formatBill(orderID int64, items []entity.OrderItem) string {
	lines := make([]string, 0, len(items)+5)
	lines = append(lines, fmt.Sprintf("Order #%d is paid!", orderID), "Show this message at the pizzeria", "")

	var total int64
	for i, item := range items {
		sum := item.Price * item.Qty
		total += sum
		lines = append(lines, fmt.Sprintf("%d. %s × %d — %d RUB", i+1, item.Name, item.Qty, sum))
	}

	lines = append(lines, "", fmt.Sprintf("Total: %d RUB", total))

	return strings.Join(lines, "\n")
}
