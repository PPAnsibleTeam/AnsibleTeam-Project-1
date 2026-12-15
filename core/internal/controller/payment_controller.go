package controller

import (
	"log/slog"
	"net/http"

	"fastorder/internal/dto"
	"fastorder/internal/service"

	"github.com/gin-gonic/gin"
)

type PaymentController struct {
	service *service.PaymentService
}

func NewPaymentController(svc *service.PaymentService) *PaymentController {
	return &PaymentController{service: svc}
}

func (pc *PaymentController) Webhook(c *gin.Context) {
	var req dto.PaymentWebhookRequest
	if err := c.ShouldBindJSON(&req); err != nil {
		c.JSON(http.StatusBadRequest, gin.H{"error": err.Error()})
		return
	}

	if err := pc.service.Confirm(c.Request.Context(), req.OrderID); err != nil {
		slog.Error("confirm payment", "order_id", req.OrderID, "error", err)
		c.JSON(http.StatusInternalServerError, gin.H{"error": "internal server error"})
		return
	}

	c.Status(http.StatusNoContent)
}
