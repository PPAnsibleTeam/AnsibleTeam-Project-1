package service

import (
	"testing"
	"time"

	"fastorder/internal/entity"
)

func TestFormatReport(t *testing.T) {
	date := time.Date(2026, time.December, 9, 12, 0, 0, 0, time.UTC)
	stats := []entity.AddressStats{
		{Address: entity.Address{Name: "Kremlevskaya St, 18"}, OrdersCount: 34, Revenue: 2450000},
		{Address: entity.Address{Name: "Baumana St, 44"}, OrdersCount: 21, Revenue: 1530000},
	}
	want := "Report for 09.12.2026\n\n" +
		"Total orders: 55\n" +
		"Total revenue: 3 980 000 RUB\n\n" +
		"By pizzeria\n" +
		"1. Kremlevskaya St, 18\n" +
		"   Orders: 34\n" +
		"   Revenue: 2 450 000 RUB\n" +
		"2. Baumana St, 44\n" +
		"   Orders: 21\n" +
		"   Revenue: 1 530 000 RUB"

	if got := formatReport(date, stats); got != want {
		t.Fatalf("unexpected report:\n%s\n\nwant:\n%s", got, want)
	}
}

func TestFormatReportWithoutPizzeriaData(t *testing.T) {
	date := time.Date(2026, time.December, 9, 12, 0, 0, 0, time.UTC)
	want := "Report for 09.12.2026\n\n" +
		"Total orders: 0\n" +
		"Total revenue: 0 RUB\n\n" +
		"By pizzeria\n" +
		"No pizzeria data available"

	if got := formatReport(date, nil); got != want {
		t.Fatalf("unexpected report:\n%s\n\nwant:\n%s", got, want)
	}
}

func TestFormatReportNumber(t *testing.T) {
	tests := []struct {
		value int64
		want  string
	}{
		{value: 0, want: "0"},
		{value: 999, want: "999"},
		{value: 1000, want: "1 000"},
		{value: 3980000, want: "3 980 000"},
	}

	for _, tt := range tests {
		if got := formatReportNumber(tt.value); got != tt.want {
			t.Errorf("formatReportNumber(%d) = %q, want %q", tt.value, got, tt.want)
		}
	}
}
