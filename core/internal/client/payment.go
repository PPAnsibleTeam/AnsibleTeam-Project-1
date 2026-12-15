package client

import (
	"bytes"
	"context"
	"encoding/json"
	"fmt"
	"net/http"
	"strconv"
	"time"
)

type PaymentClient struct {
	baseURL string
	http    *http.Client
}

func NewPaymentClient(baseURL string) *PaymentClient {
	return &PaymentClient{
		baseURL: baseURL,
		http:    &http.Client{Timeout: 5 * time.Second},
	}
}

type createPaymentRequest struct {
	OrderID int64 `json:"order_id"`
	Total   int64 `json:"total"`
}

func (c *PaymentClient) CreatePayment(ctx context.Context, orderID, total int64) error {
	body, err := json.Marshal(createPaymentRequest{OrderID: orderID, Total: total})
	if err != nil {
		return fmt.Errorf("encode payment request: %w", err)
	}

	req, err := http.NewRequestWithContext(ctx, http.MethodPost, c.baseURL+"/payments", bytes.NewReader(body))
	if err != nil {
		return fmt.Errorf("build payment request: %w", err)
	}
	req.Header.Set("Content-Type", "application/json")

	resp, err := c.http.Do(req)
	if err != nil {
		return fmt.Errorf("send payment request: %w", err)
	}
	defer resp.Body.Close()

	if resp.StatusCode != http.StatusAccepted {
		return fmt.Errorf("payment-stub returned status %d", resp.StatusCode)
	}

	return nil
}

func (c *PaymentClient) PayURL(orderID int64) string {
	return c.baseURL + "/pay/" + strconv.FormatInt(orderID, 10)
}
