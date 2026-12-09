package client

import (
	"context"
	"encoding/json"
	"net/http"
	"net/http/httptest"
	"testing"
)

func TestPaymentClientCreatesPayment(t *testing.T) {
	server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if r.Method != http.MethodPost {
			t.Errorf("expected POST, got %s", r.Method)
		}
		if r.URL.Path != "/payments" {
			t.Errorf("expected path /payments, got %s", r.URL.Path)
		}
		if contentType := r.Header.Get("Content-Type"); contentType != "application/json" {
			t.Errorf("expected application/json, got %q", contentType)
		}

		var request createPaymentRequest
		if err := json.NewDecoder(r.Body).Decode(&request); err != nil {
			t.Errorf("decode request: %v", err)
		}
		if request.OrderID != 777 || request.Total != 1747 {
			t.Errorf("unexpected request: %+v", request)
		}

		w.WriteHeader(http.StatusAccepted)
	}))
	defer server.Close()

	client := NewPaymentClient(server.URL)
	if err := client.CreatePayment(context.Background(), 777, 1747); err != nil {
		t.Fatalf("create payment: %v", err)
	}
	if payURL := client.PayURL(777); payURL != server.URL+"/pay/777" {
		t.Fatalf("unexpected payment URL %q", payURL)
	}
}

func TestPaymentClientRejectsUnexpectedStatus(t *testing.T) {
	server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, _ *http.Request) {
		w.WriteHeader(http.StatusBadRequest)
	}))
	defer server.Close()

	err := NewPaymentClient(server.URL).CreatePayment(context.Background(), 777, 1747)
	if err == nil {
		t.Fatal("expected an error for response status other than 202")
	}
}
