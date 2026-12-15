FROM golang:1.26-alpine AS builder

WORKDIR /app

COPY payment-stub/go.mod payment-stub/go.sum ./
RUN go mod download

COPY payment-stub/ .
RUN CGO_ENABLED=0 go build -o /out/payment-stub .

FROM alpine:3.24

WORKDIR /app

COPY --from=builder /out/payment-stub .

EXPOSE 8090

CMD ["./payment-stub"]
