package controller

import (
	"errors"
	"log/slog"
	"net/http"

	"fastorder/internal/dto"
	"fastorder/internal/service"

	"github.com/gin-gonic/gin"
)

type ReportController struct {
	service *service.ReportService
}

func NewReportController(svc *service.ReportService) *ReportController {
	return &ReportController{service: svc}
}

func (rc *ReportController) Get(c *gin.Context) {
	telegramID, ok := telegramIDFromQuery(c)
	if !ok {
		return
	}

	report, err := rc.service.Get(c.Request.Context(), telegramID)
	if errors.Is(err, service.ErrReportForbidden) {
		c.JSON(http.StatusForbidden, gin.H{"error": err.Error()})
		return
	}
	if err != nil {
		slog.Error("get daily report", "telegram_id", telegramID, "error", err)
		c.JSON(http.StatusInternalServerError, gin.H{"error": "internal server error"})
		return
	}

	c.JSON(http.StatusOK, dto.ReportResponse{Report: report})
}
