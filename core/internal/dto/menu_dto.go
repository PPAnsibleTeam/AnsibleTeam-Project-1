package dto

type MenuResponse struct {
	Positions []MenuPosition `json:"positions"`
}

type MenuPosition struct {
	ID    int64  `json:"id"`
	Name  string `json:"name"`
	Price int64  `json:"price"`
}
