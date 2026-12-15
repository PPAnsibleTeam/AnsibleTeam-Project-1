package controller

import (
	"errors"
	"log/slog"
	"net/http"

	"fastorder/internal/dto"
	"fastorder/internal/entity"
	"fastorder/internal/service"

	"github.com/gin-gonic/gin"
)

type OrderController struct {
	service *service.OrderService
}

func NewOrderController(svc *service.OrderService) *OrderController {
	return &OrderController{service: svc}
}

func (oc *OrderController) Create(c *gin.Context) {
	telegramID, ok := telegramIDFromQuery(c)
	if !ok {
		return
	}

	var req dto.CreateOrderRequest
	if err := c.ShouldBindJSON(&req); err != nil {
		c.JSON(http.StatusBadRequest, gin.H{"error": err.Error()})
		return
	}

	items := make([]entity.OrderItem, 0, len(req.Positions))
	for _, item := range req.Positions {
		items = append(items, entity.OrderItem{
			MenuItemID: item.PositionID,
			Qty:        item.Quantity,
		})
	}

	order, payURL, err := oc.service.Create(c.Request.Context(), telegramID, req.AddressID, items)
	if errors.Is(err, service.ErrInvalidOrder) {
		c.JSON(http.StatusBadRequest, gin.H{"error": err.Error()})
		return
	}
	if err != nil {
		slog.Error("create order", "telegram_id", telegramID, "error", err)
		c.JSON(http.StatusInternalServerError, gin.H{"error": "internal server error"})
		return
	}

	c.JSON(http.StatusCreated, dto.CreateOrderResponse{
		OrderID:    order.ID,
		Status:     order.Status,
		Total:      order.Total,
		PaymentURL: payURL,
	})
}

func (oc *OrderController) List(c *gin.Context) {
	telegramID, ok := telegramIDFromQuery(c)
	if !ok {
		return
	}

	orders, err := oc.service.ListCompleted(c.Request.Context(), telegramID)
	if err != nil {
		slog.Error("list completed orders", "telegram_id", telegramID, "error", err)
		c.JSON(http.StatusInternalServerError, gin.H{"error": "internal server error"})
		return
	}

	resp := dto.OrdersResponse{
		Orders: make([]dto.Order, 0, len(orders)),
	}
	for _, order := range orders {
		resp.Orders = append(resp.Orders, dto.Order{
			OrderID:   order.ID,
			Status:    order.Status,
			CreatedAt: order.CreatedAt,
			Address:   order.Address.Name,
			Total:     order.Total,
		})
	}

	c.JSON(http.StatusOK, resp)
}

func (oc *OrderController) Cancel(c *gin.Context) {
	telegramID, ok := telegramIDFromQuery(c)
	if !ok {
		return
	}

	cancelled, err := oc.service.CancelLast(c.Request.Context(), telegramID)
	if err != nil {
		slog.Error("cancel last order", "telegram_id", telegramID, "error", err)
		c.JSON(http.StatusInternalServerError, gin.H{"error": "internal server error"})
		return
	}
	if !cancelled {
		c.JSON(http.StatusNotFound, gin.H{"error": "no order to cancel"})
		return
	}

	c.Status(http.StatusNoContent)
}
