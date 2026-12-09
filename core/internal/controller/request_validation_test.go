package controller

import (
	"net/http"
	"strings"
	"testing"
)

func TestCreateOrderRejectsInvalidRequest(t *testing.T) {
	tests := []struct {
		name   string
		target string
		body   string
	}{
		{name: "missing telegram id", target: "/v1/orders", body: validOrderJSON},
		{name: "zero telegram id", target: "/v1/orders?telegram_id=0", body: validOrderJSON},
		{name: "missing body", target: "/v1/orders?telegram_id=1"},
		{name: "malformed json", target: "/v1/orders?telegram_id=1", body: `{`},
		{name: "missing address", target: "/v1/orders?telegram_id=1", body: `{"positions":[{"position_id":1,"quantity":1}]}`},
		{name: "empty positions", target: "/v1/orders?telegram_id=1", body: `{"address_id":1,"positions":[]}`},
		{name: "invalid position", target: "/v1/orders?telegram_id=1", body: `{"address_id":1,"positions":[{"position_id":0,"quantity":1}]}`},
		{name: "zero quantity", target: "/v1/orders?telegram_id=1", body: `{"address_id":1,"positions":[{"position_id":1,"quantity":0}]}`},
		{name: "quantity above maximum", target: "/v1/orders?telegram_id=1", body: `{"address_id":1,"positions":[{"position_id":1,"quantity":21}]}`},
	}

	controller := NewOrderController(nil)
	for _, tt := range tests {
		t.Run(tt.name, func(t *testing.T) {
			c, recorder := newTestContext(http.MethodPost, tt.target, tt.body)

			panicked := callWithoutPanic(func() { controller.Create(c) })
			if panicked {
				t.Fatal("invalid request reached the service instead of being rejected")
			}
			if recorder.Code != http.StatusBadRequest {
				t.Fatalf("expected status 400, got %d", recorder.Code)
			}
		})
	}
}

func TestPaymentWebhookRejectsInvalidRequest(t *testing.T) {
	tests := []struct {
		name string
		body string
	}{
		{name: "missing body"},
		{name: "malformed json", body: `{`},
		{name: "missing order id", body: `{"status":"succeeded"}`},
		{name: "zero order id", body: `{"order_id":0,"status":"succeeded"}`},
		{name: "missing status", body: `{"order_id":777}`},
		{name: "unsupported status", body: `{"order_id":777,"status":"failed"}`},
	}

	controller := NewPaymentController(nil)
	for _, tt := range tests {
		t.Run(tt.name, func(t *testing.T) {
			c, recorder := newTestContext(http.MethodPost, "/v1/payments/webhook", tt.body)

			panicked := callWithoutPanic(func() { controller.Webhook(c) })
			if panicked {
				t.Fatal("invalid request reached the service instead of being rejected")
			}
			if recorder.Code != http.StatusBadRequest {
				t.Fatalf("expected status 400, got %d", recorder.Code)
			}
		})
	}
}

func stringReader(value string) *strings.Reader {
	return strings.NewReader(value)
}

func callWithoutPanic(fn func()) (panicked bool) {
	defer func() {
		panicked = recover() != nil
	}()
	fn()
	return false
}

const validOrderJSON = `{"address_id":1,"positions":[{"position_id":1,"quantity":1}]}`
