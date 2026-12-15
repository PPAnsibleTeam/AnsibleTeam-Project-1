package main

import (
	"log/slog"
	"net/http"
	"os"
	"time"
)

type App struct {
	cfg    *Config
	client *http.Client
}

func NewApp(cfg *Config) *App {
	return &App{
		cfg:    cfg,
		client: &http.Client{Timeout: 5 * time.Second},
	}
}

func main() {
	cfg, err := LoadConfig()
	if err != nil {
		slog.Error("failed to load config", "error", err)
		os.Exit(1)
	}

	slog.Info("payment-stub config loaded", "port", cfg.Port, "delay", cfg.Delay, "webhook_url", cfg.WebhookURL)

	app := NewApp(cfg)

	mux := http.NewServeMux()
	mux.HandleFunc("GET /health", app.health)
	mux.HandleFunc("POST /payments", app.createPayment)

	slog.Info("payment-stub started", "port", cfg.Port)
	if err := http.ListenAndServe(":"+cfg.Port, mux); err != nil {
		slog.Error("server stopped", "error", err)
		os.Exit(1)
	}
}
