package main

import (
	"context"
	"log"
	"log/slog"
	"os"

	"fastorder/internal/client"
	"fastorder/internal/config"
	"fastorder/internal/controller"
	"fastorder/internal/repository"
	"fastorder/internal/router"
	"fastorder/internal/service"
)

func main() {
	log.SetOutput(os.Stdout)

	cfg, err := config.Load()
	if err != nil {
		slog.Error("load config", "error", err)
		os.Exit(1)
	}

	ctx := context.Background()

	writePool, err := config.ConnectDatabase(ctx, "write", cfg.WriteDSN)
	if err != nil {
		slog.Error("connect to database", "error", err)
		os.Exit(1)
	}
	defer writePool.Close()

	readPool, err := config.ConnectDatabase(ctx, "read", cfg.ReadDSN)
	if err != nil {
		slog.Error("connect to database", "error", err)
		os.Exit(1)
	}
	defer readPool.Close()

	pools := repository.Pools{Write: writePool, Read: readPool}

	paymentClient := client.NewPaymentClient(cfg.PaymentURL)
	botClient := client.NewBotClient(cfg.BotURL)

	addressRepo := repository.NewAddressRepository(pools)
	menuRepo := repository.NewMenuRepository(pools)
	orderRepo := repository.NewOrderRepository(pools)
	paymentRepo := repository.NewPaymentRepository(pools)
	reportRepo := repository.NewReportRepository(pools)

	addressService := service.NewAddressService(addressRepo)
	menuService := service.NewMenuService(menuRepo)
	orderService := service.NewOrderService(orderRepo, menuRepo, paymentClient)
	paymentService := service.NewPaymentService(paymentRepo, botClient)
	reportService := service.NewReportService(reportRepo)

	r := router.New(
		controller.NewMenuController(menuService),
		controller.NewAddressController(addressService),
		controller.NewOrderController(orderService),
		controller.NewReportController(reportService),
		controller.NewPaymentController(paymentService),
	)

	if err := r.Run(":" + cfg.Port); err != nil {
		slog.Error("server failed", "error", err)
		os.Exit(1)
	}
}
