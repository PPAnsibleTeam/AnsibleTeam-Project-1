.PHONY: up up-core up-payment-stub up-db build down down-core down-payment-stub \
		restart clean logs logs-core logs-payment-stub logs-db docs \
		dev-core-air dev-core dev-payment-stub

# Docker Compose
up:
	docker compose up -d

up-core:
	docker compose up -d --build core

up-payment-stub:
	docker compose up -d --build payment-stub

up-db:
	docker compose up -d --build postgres db-migrate

build:
	docker compose build

down:
	docker compose down

down-core:
	docker compose down core

down-payment-stub:
	docker compose down payment-stub

restart: down up

clean:
	docker compose down -t 0 -v

logs:
	docker compose logs -f

logs-core:
	docker compose logs -f core

logs-payment-stub:
	docker compose logs -f payment-stub

logs-db:
	docker compose logs -f postgres

docs:
	PIZZA_BOT_TOKEN=swagger-only docker compose up -d swagger-ui

# Local
dev-core-air:
	cd core && air

dev-core:
	cd core && go run .

dev-payment-stub:
	cd payment-stub && go run .
