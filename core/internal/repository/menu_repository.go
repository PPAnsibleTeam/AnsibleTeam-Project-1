package repository

import (
	"context"
	"fmt"

	"fastorder/internal/entity"
	"fastorder/internal/sqlcgen"
)

type MenuRepository struct {
	read *sqlcgen.Queries
}

func NewMenuRepository(pools Pools) *MenuRepository {
	return &MenuRepository{
		read: sqlcgen.New(pools.Read),
	}
}

func (r *MenuRepository) List(ctx context.Context) ([]entity.MenuItem, error) {
	rows, err := r.read.ListMenu(ctx)
	if err != nil {
		return nil, fmt.Errorf("list menu: %w", err)
	}

	menu := make([]entity.MenuItem, 0, len(rows))
	for _, row := range rows {
		menu = append(menu, entity.MenuItem{
			ID:    row.MenuID,
			Name:  row.MenuName,
			Price: row.MenuPrice,
		})
	}

	return menu, nil
}
