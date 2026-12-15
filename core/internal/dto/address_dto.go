package dto

type AddressesResponse struct {
	Addresses []Address `json:"addresses"`
}

type Address struct {
	ID      int64  `json:"id"`
	Address string `json:"address"`
}
