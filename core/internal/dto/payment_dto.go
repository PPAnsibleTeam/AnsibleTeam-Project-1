package dto

type PaymentWebhookRequest struct {
	OrderID int64  `json:"order_id" binding:"required,gt=0"`
	Status  string `json:"status" binding:"required,eq=succeeded"`
}
