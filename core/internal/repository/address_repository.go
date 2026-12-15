package repository

import (
	"context"
	"fmt"

	"fastorder/internal/entity"
	"fastorder/internal/sqlcgen"
)

type AddressRepository struct {
	read *sqlcgen.Queries
}

func NewAddressRepository(pools Pools) *AddressRepository {
	return &AddressRepository{
		read: sqlcgen.New(pools.Read),
	}
}

func (r *AddressRepository) List(ctx context.Context) ([]entity.Address, error) {
	rows, err := r.read.ListAddresses(ctx)
	if err != nil {
		return nil, fmt.Errorf("list addresses: %w", err)
	}

	addresses := make([]entity.Address, 0, len(rows))
	for _, row := range rows {
		addresses = append(addresses, entity.Address{
			ID:   row.AddressID,
			Name: row.AddressName,
		})
	}

	return addresses, nil
}
