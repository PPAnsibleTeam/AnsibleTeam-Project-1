package service

import (
	"testing"

	"fastorder/internal/entity"
)

func TestFormatBill(t *testing.T) {
	items := []entity.OrderItem{
		{Name: "Margherita", Qty: 2, Price: 549},
		{Name: "Pepperoni", Qty: 1, Price: 649},
	}
	want := "Order #777 is paid!\n" +
		"Show this message at the pizzeria\n\n" +
		"1. Margherita × 2 — 1098 RUB\n" +
		"2. Pepperoni × 1 — 649 RUB\n\n" +
		"Total: 1747 RUB"

	if got := formatBill(777, items); got != want {
		t.Fatalf("unexpected bill:\n%s\n\nwant:\n%s", got, want)
	}
}
