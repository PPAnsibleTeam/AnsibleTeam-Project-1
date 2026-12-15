package controller

import (
	"log/slog"
	"net/http"

	"fastorder/internal/dto"
	"fastorder/internal/service"

	"github.com/gin-gonic/gin"
)

type MenuController struct {
	service *service.MenuService
}

func NewMenuController(svc *service.MenuService) *MenuController {
	return &MenuController{service: svc}
}

func (mc *MenuController) List(c *gin.Context) {
	menu, err := mc.service.List(c.Request.Context())
	if err != nil {
		slog.Error("list menu", "error", err)
		c.JSON(http.StatusInternalServerError, gin.H{"error": "internal server error"})
		return
	}

	resp := dto.MenuResponse{
		Positions: make([]dto.MenuPosition, 0, len(menu)),
	}
	for _, m := range menu {
		resp.Positions = append(resp.Positions, dto.MenuPosition{
			ID:    m.ID,
			Name:  m.Name,
			Price: m.Price,
		})
	}

	c.JSON(http.StatusOK, resp)
}
