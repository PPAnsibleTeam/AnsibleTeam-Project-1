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

type BotClient struct {
	baseURL string
	http    *http.Client
}

func NewBotClient(baseURL string) *BotClient {
	return &BotClient{
		baseURL: baseURL,
		http:    &http.Client{Timeout: 5 * time.Second},
	}
}

type sendBillRequest struct {
	Bill string `json:"bill"`
}

func (c *BotClient) SendBill(ctx context.Context, telegramID int64, bill string) error {
	body, err := json.Marshal(sendBillRequest{Bill: bill})
	if err != nil {
		return fmt.Errorf("encode bill request: %w", err)
	}

	url := c.baseURL + "/v1/confirm?telegram_id=" + strconv.FormatInt(telegramID, 10)
	req, err := http.NewRequestWithContext(ctx, http.MethodPost, url, bytes.NewReader(body))
	if err != nil {
		return fmt.Errorf("build bill request: %w", err)
	}
	req.Header.Set("Content-Type", "application/json")

	resp, err := c.http.Do(req)
	if err != nil {
		return fmt.Errorf("send bill request: %w", err)
	}
	defer resp.Body.Close()

	if resp.StatusCode != http.StatusOK {
		return fmt.Errorf("bot returned status %d", resp.StatusCode)
	}

	return nil
}
