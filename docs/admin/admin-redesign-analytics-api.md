# Admin Redesign Analytics API

Status: implemented and verified on PostgreSQL 17, 29 November 2026.

## Endpoints

| Method | Endpoint | Access | Status |
| --- | --- | --- | --- |
| `POST` | `/api/v1/visitor-events` | Public/session, CSRF required | Ready |
| `GET` | `/api/v1/admin/analytics/overview` | `PLATFORM_ADMIN` | Ready |
| `GET` | `/api/v1/admin/visitor-analytics/summary` | `PLATFORM_ADMIN` | Ready |
| `GET` | `/api/v1/admin/visitor-analytics/events` | `PLATFORM_ADMIN` | Ready |
| `GET` | `/api/v1/admin/user-analysis` | `PLATFORM_ADMIN` | Ready |

All period filters use `[from, to)`. Periods cannot exceed 400 days. Timestamp values are UTC ISO-8601;
`timezone` controls grouping labels only and defaults to `Asia/Jakarta`.

## Platform Analytics

`GET /api/v1/admin/analytics/overview?from={instant}&to={instant}&granularity=DAY&timezone=Asia/Jakarta`

- `granularity`: `DAY` or `WEEK`.
- Registration uses `app_user.created_at`.
- Created order uses `purchase_order.created_at`.
- Paid order and gross revenue use unique orders with `status=PAID` and `updated_at` in the period.
- Revenue and amount distribution are separated by currency.
- Every money object contains `currency`, `amountMinor`, and `currencyExponent`.
- Current exponent mapping: IDR/JPY/KRW `0`; other supported ISO currencies default to `2`.

## Visitor Ingestion

`POST /api/v1/visitor-events`

```json
{
  "clientEventId": "f6f711e3-11f9-4c96-97ad-45b102b653bf",
  "visitorId": "frontend-generated-pseudonymous-id",
  "source": "direct",
  "type": "ACCESS",
  "path": "/",
  "orderId": null,
  "occurredAt": "2026-11-29T03:00:00Z"
}
```

- Types: `ACCESS`, `REGISTRATION`, `CHECKOUT`, `EXAM_SESSION`.
- `clientEventId` makes ingestion idempotent.
- `visitorId` is never stored directly. Backend stores a SHA-256 value salted by `VISITOR_ANALYTICS_SALT`.
- `orderId` is optional and only accepted when it belongs to the authenticated user.
- Events may be at most seven days old and five minutes in the future.
- Raw IP, cookie, token, provider signature, and browser fingerprint are not stored.
- CSRF remains required to reduce cross-site event injection.

Production must set a stable secret value:

```properties
VISITOR_ANALYTICS_SALT=replace-with-a-secret-stable-random-value
```

Changing this salt breaks unique-visitor continuity across old and new events.

## Visitor Reports

`GET /api/v1/admin/visitor-analytics/summary?from={instant}&to={instant}&timezone=Asia/Jakarta&source=direct`

- `accessEvents` counts access events.
- `uniqueVisitors` counts distinct salted visitor hashes on access events.
- Registration, checkout, and exam session counts remain separate event counts.
- Unique exam participants use authenticated user ID when available, otherwise the visitor hash.
- Paid orders and revenue use checkout events linked to owned orders.

`GET /api/v1/admin/visitor-analytics/events`

Required query: `from`, `to`. Optional query: `search`, `source`, `type`, `offset`, `limit`.
The returned `visitorId` is only the first 16 characters of the server-side hash and is not the submitted ID.

## User Analysis

`GET /api/v1/admin/user-analysis`

Filters: `search`, `status`, `role`, `subscriptionStatus`, `from`, `to`, `offset`, `limit`.

The read model contains account data, email verification time, active subscription and plan, total/completed/recent
attempts, average latest score per attempt, last authoritative attempt/order activity, and order totals separated by
currency. It intentionally does not invent phone, WhatsApp verification, referral, location, client device, total
study duration, or login history because those sources are not stored authoritatively yet.

## Retention and Operations

- `visitor_event` is documented for a maximum retention of 395 days.
- A scheduled purge job is not implemented yet; operations must add it before production retention enforcement can
  be claimed.
- Analytics endpoints query transactional tables directly. For larger production volume, introduce rollups or a
  reporting replica without changing the response contract.
- Refund gross/net time series, provider fees, payment channel, invoice number, campaign snapshot, dependency health,
  and audit aggregates remain separate follow-up work because the current schema does not hold all authoritative data.

## Verification

`AdminAnalyticsIntegrationTests` covers migration V24, ingestion replay, pseudonymization, source/type filtering,
pagination, multi-currency/exponent behavior, user-analysis aggregation, and rejection of non-admin access.
