package controller

import (
	"log/slog"
	"net/http"

	"fastorder/internal/dto"
	"fastorder/internal/service"

	"github.com/gin-gonic/gin"
)

type AddressController struct {
	service *service.AddressService
}

func NewAddressController(svc *service.AddressService) *AddressController {
	return &AddressController{service: svc}
}

func (ac *AddressController) List(c *gin.Context) {
	addresses, err := ac.service.List(c.Request.Context())
	if err != nil {
		slog.Error("list addresses", "error", err)
		c.JSON(http.StatusInternalServerError, gin.H{"error": "internal server error"})
		return
	}

	resp := dto.AddressesResponse{
		Addresses: make([]dto.Address, 0, len(addresses)),
	}
	for _, a := range addresses {
		resp.Addresses = append(resp.Addresses, dto.Address{
			ID:      a.ID,
			Address: a.Name,
		})
	}

	c.JSON(http.StatusOK, resp)
}
