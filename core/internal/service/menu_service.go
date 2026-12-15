package service

import (
	"context"

	"fastorder/internal/entity"
	"fastorder/internal/repository"
)

type MenuService struct {
	repo *repository.MenuRepository
}

func NewMenuService(repo *repository.MenuRepository) *MenuService {
	return &MenuService{repo: repo}
}

func (s *MenuService) List(ctx context.Context) ([]entity.MenuItem, error) {
	return s.repo.List(ctx)
}
