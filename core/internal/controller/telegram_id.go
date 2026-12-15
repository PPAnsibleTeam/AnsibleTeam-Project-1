package controller

import (
	"net/http"
	"strconv"

	"github.com/gin-gonic/gin"
)

func telegramIDFromQuery(c *gin.Context) (int64, bool) {
	id, err := strconv.ParseInt(c.Query("telegram_id"), 10, 64)
	if err != nil || id <= 0 {
		c.JSON(http.StatusBadRequest, gin.H{"error": "telegram_id must be a positive integer"})
		return 0, false
	}

	return id, true
}
