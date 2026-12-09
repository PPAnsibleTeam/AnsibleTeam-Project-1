package client

import (
	"context"
	"encoding/json"
	"net/http"
	"net/http/httptest"
	"testing"
)

func TestBotClientSendsBill(t *testing.T) {
	server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if r.Method != http.MethodPost {
			t.Errorf("expected POST, got %s", r.Method)
		}
		if r.URL.Path != "/v1/confirm" {
			t.Errorf("expected path /v1/confirm, got %s", r.URL.Path)
		}
		if telegramID := r.URL.Query().Get("telegram_id"); telegramID != "123456789" {
			t.Errorf("expected telegram_id 123456789, got %q", telegramID)
		}
		if contentType := r.Header.Get("Content-Type"); contentType != "application/json" {
			t.Errorf("expected application/json, got %q", contentType)
		}

		var request sendBillRequest
		if err := json.NewDecoder(r.Body).Decode(&request); err != nil {
			t.Errorf("decode request: %v", err)
		}
		if request.Bill != "bill text" {
			t.Errorf("expected bill text, got %q", request.Bill)
		}

		w.WriteHeader(http.StatusOK)
	}))
	defer server.Close()

	client := NewBotClient(server.URL)
	if err := client.SendBill(context.Background(), 123456789, "bill text"); err != nil {
		t.Fatalf("send bill: %v", err)
	}
}

func TestBotClientRejectsUnexpectedStatus(t *testing.T) {
	server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, _ *http.Request) {
		w.WriteHeader(http.StatusBadRequest)
	}))
	defer server.Close()

	err := NewBotClient(server.URL).SendBill(context.Background(), 123456789, "bill text")
	if err == nil {
		t.Fatal("expected an error for response status other than 200")
	}
}
