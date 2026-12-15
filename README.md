# FastOrder

Учебный проект для заказа пиццы на самовывоз через Telegram.
В боте можно выбрать пиццерию, собрать заказ и получить чек после того, как заглушка оплаты подтвердит платеж

![Чек заказа в Telegram-боте FastOrder](assets/order-bill.png)

## Стек

**Telegram-бот (`bot`):** Java, Spring Boot, TelegramBots, Redis.<br>
**Сервис заказов (`core`):** Go, Gin, pgx, sqlc.<br>
**Заглушка оплаты (`payment-stub`):** Go, net/http.<br>
**СУБД:** PostgreSQL.<br>
**Инфраструктура:** Docker Compose, HAProxy.<br>
**Документация API:** OpenAPI, Swagger UI.

## Функционал

**Покупатель** может:

- выбрать пиццерию и посмотреть меню с ценами;
- собрать корзину и оформить заказ на самовывоз;
- отменить последний неоплаченный заказ;
- получить чек в Telegram после подтверждения оплаты;
- посмотреть пять последних оплаченных заказов.

**Управляющий** может получить дневной отчет по команде `/report`.
В отчете указаны количество заказов и выручка по каждой пиццерии, а также итоги по сети.

## Быстрый старт

Для запуска понадобятся Docker с Docker Compose и токен Telegram-бота, полученный у [BotFather](https://t.me/BotFather).

#### 1. Настройка переменных окружения

В корне проекта скопируйте `.env.example` в `.env`:

```bash
cp .env.example .env
```

Подставьте токен от BotFather и задайте пароли PostgreSQL

```dotenv
# Токен Telegram-бота
PIZZA_BOT_TOKEN=replace-with-your-bot-token

# Настройки PostgreSQL
POSTGRES_DB=food_bot
POSTGRES_USER=postgres
POSTGRES_PASSWORD=replace-with-your-postgres-password

# Пароли ролей PostgreSQL для миграций, репликации и core
MIGRATOR_PASSWORD=replace-with-your-migrator-password
REPLICATOR_PASSWORD=replace-with-your-replicator-password
BOT_PASSWORD=replace-with-your-app-bot-password

# Задержка подтверждения оплаты в секундах
PAYMENT_DELAY_SEC=15
```

#### 2. Запуск

```bash
make build
make up
```

> **Примечание:** если Make не установлен, выполните `docker compose up -d --build`

После запуска откройте своего бота в Telegram и отправьте `/start`

## Команды Make

Команды выполняются из корня репозитория.

| Команда          | Что делает                                        |
|------------------|---------------------------------------------------|
| `make logs`      | Показывает логи всех сервисов                     |
| `make down`      | Останавливает сервисы, сохраняя данные PostgreSQL |
| `make logs-core` | Показывает логи сервиса заказов                   |
| `make up-core`   | Пересобирает и запускает сервис заказов           |

Полный список в [Makefile](Makefile)

## Лицензия

Проект распространяется по лицензии [MIT](LICENSE)
