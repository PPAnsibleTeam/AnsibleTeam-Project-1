package entity

import "time"

const (
	OrderStatusLinkReady = "link_ready"
	OrderStatusCompleted = "completed"
	OrderStatusCancelled = "cancelled"
)

type Order struct {
	ID        int64
	Status    string
	Address   Address
	Positions []OrderItem
	Total     int64
	CreatedAt time.Time
}

type OrderItem struct {
	MenuItemID int64
	Name       string
	Qty        int64
	Price      int64
}
