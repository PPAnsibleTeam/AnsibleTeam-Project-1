package config

import (
	"errors"
	"os"

	"github.com/joho/godotenv"
)

type AppConfig struct {
	Port string

	WriteDSN string
	ReadDSN  string

	PaymentURL string
	BotURL     string
}

func Load() (*AppConfig, error) {
	if err := godotenv.Load(); err != nil && !os.IsNotExist(err) {
		return nil, err
	}

	cfg := &AppConfig{
		Port:       os.Getenv("CORE_HTTP_PORT"),
		WriteDSN:   os.Getenv("CORE_WRITE_DSN"),
		ReadDSN:    os.Getenv("CORE_READ_DSN"),
		PaymentURL: os.Getenv("CORE_PAYMENT_URL"),
		BotURL:     os.Getenv("CORE_BOT_URL"),
	}

	if cfg.Port == "" {
		cfg.Port = "8080"
	}
	if cfg.WriteDSN == "" {
		return nil, errors.New("CORE_WRITE_DSN is not set")
	}
	if cfg.ReadDSN == "" {
		return nil, errors.New("CORE_READ_DSN is not set")
	}
	if cfg.PaymentURL == "" {
		return nil, errors.New("CORE_PAYMENT_URL is not set")
	}
	if cfg.BotURL == "" {
		return nil, errors.New("CORE_BOT_URL is not set")
	}

	return cfg, nil
}
