FROM golang:1.26-alpine AS builder

WORKDIR /app

COPY core/go.mod core/go.sum ./
RUN go mod download

COPY core/ .
RUN CGO_ENABLED=0 go build -o /out/fastorder .

FROM alpine:3.24

WORKDIR /app

COPY --from=builder /out/fastorder .

EXPOSE 8080

CMD ["./fastorder"]
