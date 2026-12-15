# FastOrder API contract

[`openapi.yaml`](openapi.yaml) is the proposed machine-readable contract between
the Java bot and the Go core service. It also describes the callback from the
core service to the bot after an order is paid.

The contract is based on the API table in the current specification and the
team decisions made after that table was written:

- monetary values are integer rubles;
- user-specific requests pass `telegram_id` as a query parameter;
- a user is created on the first order instead of through `/signup`;
- menu, address, order, and Telegram identifiers are integers.

The following details should be confirmed by the team before changing the
contract status from `proposed`:

- exact HTTP error codes for a missing order, another user's order, and an
  attempt to cancel a paid order;
- whether the daily report always means the current day or needs a date query
  parameter;
- authentication of the payment and bot callback endpoints.

## Swagger UI

From the repository root, run:

```bash
make docs
```

Open <http://localhost:8082>. Stop it with `make down`.

## Validation

The same command used in CI can be run locally:

```bash
npx --yes @redocly/cli@2.84.0 lint api/openapi.yaml
```
