package main

import (
	"encoding/json"
	"log/slog"
	"net/http"
)

type paymentRequest struct {
	OrderID int64 `json:"order_id"`
	Total   int64 `json:"total"`
}

func (a *App) createPayment(w http.ResponseWriter, r *http.Request) {
	var req paymentRequest
	if err := json.NewDecoder(r.Body).Decode(&req); err != nil {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "invalid JSON"})
		return
	}
	if req.OrderID <= 0 {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "order_id must be positive"})
		return
	}
	if req.Total < 0 {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "total must be non-negative"})
		return
	}

	slog.Info("payment accepted", "order_id", req.OrderID, "total", req.Total)
	go a.sendWebhook(req.OrderID)

	w.WriteHeader(http.StatusAccepted)
}

func (a *App) health(w http.ResponseWriter, r *http.Request) {
	writeJSON(w, http.StatusOK, map[string]string{"status": "ok"})
}

func writeJSON(w http.ResponseWriter, status int, body any) {
	w.Header().Set("Content-Type", "application/json")
	w.WriteHeader(status)
	if err := json.NewEncoder(w).Encode(body); err != nil {
		slog.Error("failed to write response", "error", err)
	}
}
