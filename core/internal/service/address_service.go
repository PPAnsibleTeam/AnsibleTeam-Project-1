package service

import (
	"context"

	"fastorder/internal/entity"
	"fastorder/internal/repository"
)

type AddressService struct {
	repo *repository.AddressRepository
}

func NewAddressService(repo *repository.AddressRepository) *AddressService {
	return &AddressService{repo: repo}
}

func (s *AddressService) List(ctx context.Context) ([]entity.Address, error) {
	return s.repo.List(ctx)
}
