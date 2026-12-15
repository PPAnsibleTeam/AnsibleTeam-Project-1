package controller

import (
	"net/http"
	"net/http/httptest"
	"testing"

	"github.com/gin-gonic/gin"
)

func TestTelegramIDFromQueryAcceptsPositiveInteger(t *testing.T) {
	c, _ := newTestContext(http.MethodGet, "/?telegram_id=123456789", "")

	id, ok := telegramIDFromQuery(c)

	if !ok {
		t.Fatal("expected positive telegram_id to be accepted")
	}
	if id != 123456789 {
		t.Fatalf("expected telegram_id 123456789, got %d", id)
	}
}

func TestTelegramIDFromQueryRejectsInvalidValues(t *testing.T) {
	tests := []struct {
		name  string
		query string
	}{
		{name: "missing", query: ""},
		{name: "zero", query: "?telegram_id=0"},
		{name: "negative", query: "?telegram_id=-1"},
		{name: "not a number", query: "?telegram_id=abc"},
	}

	for _, tt := range tests {
		t.Run(tt.name, func(t *testing.T) {
			c, recorder := newTestContext(http.MethodGet, "/"+tt.query, "")

			id, ok := telegramIDFromQuery(c)

			if ok {
				t.Fatalf("expected telegram_id to be rejected, got %d", id)
			}
			if recorder.Code != http.StatusBadRequest {
				t.Fatalf("expected status 400, got %d", recorder.Code)
			}
		})
	}
}

func newTestContext(method, target, body string) (*gin.Context, *httptest.ResponseRecorder) {
	gin.SetMode(gin.TestMode)
	recorder := httptest.NewRecorder()
	c, _ := gin.CreateTestContext(recorder)
	c.Request = httptest.NewRequest(method, target, stringReader(body))
	if body != "" {
		c.Request.Header.Set("Content-Type", "application/json")
	}
	return c, recorder
}
