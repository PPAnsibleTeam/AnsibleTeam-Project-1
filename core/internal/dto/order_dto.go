package dto

import "time"

type CreateOrderRequest struct {
	AddressID int64      `json:"address_id" binding:"required,gt=0"`
	Positions []CartItem `json:"positions" binding:"required,min=1,dive"`
}

type CartItem struct {
	PositionID int64 `json:"position_id" binding:"required,gt=0"`
	Quantity   int64 `json:"quantity" binding:"required,min=1,max=20"`
}

type CreateOrderResponse struct {
	OrderID    int64  `json:"order_id"`
	Status     string `json:"status"`
	Total      int64  `json:"total"`
	PaymentURL string `json:"payment_url"`
}

type OrdersResponse struct {
	Orders []Order `json:"orders"`
}

type Order struct {
	OrderID   int64     `json:"order_id"`
	Status    string    `json:"status"`
	CreatedAt time.Time `json:"created_at"`
	Address   string    `json:"address"`
	Total     int64     `json:"total"`
}
