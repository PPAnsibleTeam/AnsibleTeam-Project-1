package main

import (
	"errors"
	"os"
	"strconv"
	"time"

	"github.com/joho/godotenv"
)

type Config struct {
	Port       string
	Delay      time.Duration
	WebhookURL string
}

func LoadConfig() (*Config, error) {
	if err := godotenv.Load(); err != nil && !os.IsNotExist(err) {
		return nil, err
	}

	cfg := &Config{
		Port:       os.Getenv("PAYMENT_HTTP_PORT"),
		Delay:      15 * time.Second,
		WebhookURL: os.Getenv("PAYMENT_WEBHOOK_URL"),
	}

	if cfg.Port == "" {
		cfg.Port = "8090"
	}
	if s := os.Getenv("PAYMENT_DELAY_SEC"); s != "" {
		sec, err := strconv.Atoi(s)
		if err != nil || sec < 0 {
			return nil, errors.New("invalid PAYMENT_DELAY_SEC")
		}
		cfg.Delay = time.Duration(sec) * time.Second
	}
	if cfg.WebhookURL == "" {
		return nil, errors.New("PAYMENT_WEBHOOK_URL is not set")
	}

	return cfg, nil
}
