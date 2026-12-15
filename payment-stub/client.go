package main

import (
	"bytes"
	"encoding/json"
	"log/slog"
	"net/http"
	"time"
)

type webhookRequest struct {
	OrderID int64  `json:"order_id"`
	Status  string `json:"status"`
}

func (a *App) sendWebhook(orderID int64) {
	time.Sleep(a.cfg.Delay)

	body, err := json.Marshal(webhookRequest{OrderID: orderID, Status: "succeeded"})
	if err != nil {
		slog.Error("failed to encode webhook", "order_id", orderID, "error", err)
		return
	}

	resp, err := a.client.Post(a.cfg.WebhookURL, "application/json", bytes.NewReader(body))
	if err != nil {
		slog.Error("webhook failed", "order_id", orderID, "error", err)
		return
	}
	defer resp.Body.Close()

	if resp.StatusCode != http.StatusNoContent {
		slog.Error("webhook rejected", "order_id", orderID, "status", resp.StatusCode)
		return
	}

	slog.Info("webhook sent", "order_id", orderID)
}
