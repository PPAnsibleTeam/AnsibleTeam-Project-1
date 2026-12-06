package service

import (
	"context"
	"errors"
	"fmt"
	"strconv"
	"strings"
	"time"

	"fastorder/internal/entity"
	"fastorder/internal/repository"
)

var ErrReportForbidden = errors.New("report access denied")

type ReportService struct {
	reports *repository.ReportRepository
}

func NewReportService(reports *repository.ReportRepository) *ReportService {
	return &ReportService{reports: reports}
}

func (s *ReportService) Get(ctx context.Context, telegramID int64) (string, error) {
	isAdmin, err := s.reports.IsAdmin(ctx, telegramID)
	if err != nil {
		return "", err
	}
	if !isAdmin {
		return "", ErrReportForbidden
	}

	date := time.Now().UTC()
	stats, err := s.reports.DailyStats(ctx, telegramID)
	if err != nil {
		return "", err
	}

	return formatReport(date, stats), nil
}

func formatReport(date time.Time, stats []entity.AddressStats) string {
	var totalOrders, totalRevenue int64
	for _, address := range stats {
		totalOrders += address.OrdersCount
		totalRevenue += address.Revenue
	}

	lines := make([]string, 0, 7+len(stats)*3)
	lines = append(lines,
		fmt.Sprintf("Report for %s", date.Format("02.01.2006")),
		"",
		fmt.Sprintf("Total orders: %s", formatReportNumber(totalOrders)),
		fmt.Sprintf("Total revenue: %s RUB", formatReportNumber(totalRevenue)),
		"",
		"By pizzeria",
	)
	if len(stats) == 0 {
		lines = append(lines, "No pizzeria data available")
	}
	for i, address := range stats {
		lines = append(lines,
			fmt.Sprintf("%d. %s", i+1, address.Address.Name),
			fmt.Sprintf("   Orders: %s", formatReportNumber(address.OrdersCount)),
			fmt.Sprintf("   Revenue: %s RUB", formatReportNumber(address.Revenue)),
		)
	}

	return strings.Join(lines, "\n")
}

func formatReportNumber(value int64) string {
	digits := strconv.FormatInt(value, 10)
	for i := len(digits) - 3; i > 0; i -= 3 {
		digits = digits[:i] + " " + digits[i:]
	}
	return digits
}
