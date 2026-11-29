# Backend Plan: User Redesign Additions

## Goal

Add the missing user-facing contracts described in `USER-REDESIGN-BACKEND-NOTES.md` without breaking the existing dashboard, catalog, learning, membership, attempt, result, and leaderboard APIs.

## Current Backend Baseline

- `GET /api/v1/users/current/dashboard` already returns activity totals, score trends, streak, recent activity, quota, and membership.
- `GET /api/v1/plans` and `GET /api/v1/plans/{id}` already expose active premium plans.
- Database tables already exist for `plan`, `purchase_order`, `payment_event`, `subscription`, and `entitlement_grant`.
- Existing attempt, answer, scoring, result, and question snapshot infrastructure should be reused for the initial assessment.
- `GET /api/v1/catalog/tryouts` already returns live tryout cards.
- Cohort leaderboard and current-user rank already exist, but historical comparison snapshots do not.

## Delivery Strategy

Implement this as backward-compatible phases. New response fields must be additive and nullable until their data source is fully configured.

## Confirmed Product Decisions

- Payment provider: Midtrans. Start with Midtrans Snap unless a required payment method later needs the Core API.
- Payment success is accepted only from a verified Midtrans webhook. Customers cannot manually confirm successful payment.
- Initial assessment can be completed only once per user.
- Admin selects and replaces the 12 assessment questions from published master question data.
- Daily and weekly goals use global rules differentiated by membership tier.
- Students earn points after completing eligible free practice or tryout activity.
- Points are spendable and can be exchanged for additional practice or tryout quota.
- Delivery starts with low-risk additive changes before payment and assessment workflows.

## Phase 1: Premium Checkout and Membership Activation

### API contracts

- `POST /api/v1/checkout-sessions`
- `GET /api/v1/checkout-sessions/{id}`
- `GET /api/v1/payments/{id}`
- Midtrans callback endpoint under `/api/v1/payments/webhooks/midtrans`.
- Do not expose a public client-side `confirm` operation that can mark payment successful without provider verification. If a manual/internal confirmation endpoint is required, restrict it to an internal/admin role and audit it.
- Use Midtrans Snap first and isolate it behind a provider adapter so Core API or another provider can be added later.

### Data model

- Extend `purchase_order` with checkout expiry, provider, provider reference, payment instructions, last status update, and revision/version fields where missing.
- Store the server-side plan snapshot, amount, currency, duration, and benefits at checkout creation.
- Add a uniqueness constraint for provider transaction/reference identifiers.
- Store every callback as an append-only `payment_event` with signature status and redacted payload.
- Use the existing `subscription` and `entitlement_grant` tables for membership activation.

### Rules

- Checkout creation requires an active plan and an `Idempotency-Key`.
- Price and duration always come from the backend plan snapshot, never the request body.
- One idempotency key and payload must return the same checkout response; a changed payload must return conflict.
- Payment transition processing must be idempotent and monotonic.
- Membership is granted only after a verified provider event reaches a paid/settled state.
- Verify the Midtrans signature server-side and query Midtrans transaction status for sensitive or ambiguous callbacks.
- Expired, cancelled, failed, or unverified events must never activate membership.
- Replayed webhooks must not create duplicate subscriptions or grants.

### Tests

- Active/inactive plan checkout.
- Idempotent checkout retry and payload conflict.
- Amount tampering rejection.
- Invalid signature and replayed webhook.
- Paid event activates membership once.
- Failed/expired payment does not activate membership.
- Concurrent paid callbacks remain single-grant.

## Phase 2: Initial Assessment

### API contracts

- `GET /api/v1/users/current/initial-assessment`
- `POST /api/v1/initial-assessments/attempts`
- `GET /api/v1/initial-assessments/attempts/{attemptId}`
- `PUT /api/v1/initial-assessments/attempts/{attemptId}/answers/{position}`
- `POST /api/v1/initial-assessments/attempts/{attemptId}/finalize`
- `GET /api/v1/initial-assessments/attempts/{attemptId}/result`

### Data model

- Create an assessment definition/version table with status and exactly 12 ordered question-version references.
- Add an assessment attempt type or explicit assessment relation without weakening current TRYOUT/PRACTICE constraints.
- Reuse immutable attempt question snapshots, answer revisions, score runs, and section scores.
- Persist completion time and result version so completed results remain reopenable after assessment revisions.

### Rules

- Only one active assessment version is available to customers.
- Publishing an assessment version requires exactly 12 distinct, published, eligible question versions.
- A customer can have at most one active assessment attempt.
- A customer with a completed initial assessment cannot create another attempt.
- Starting twice returns the same active attempt or a deterministic conflict; it must not create duplicates.
- Positions are fixed from 1 through 12 and cannot be reshuffled after start.
- Finalization is idempotent and locks further answer mutation.
- Strengths and improvements are derived from section/subtest scores using a documented threshold, not generated labels from the frontend.

### Administration

- Add admin endpoints to create a draft assessment version, assign/reorder the 12 questions, validate it, and publish it.
- Question selection searches published master questions and stores immutable question/version references.
- Audit publication and replacement with a reason and optimistic revision.

### Tests

- Exactly-12 publish guard.
- Duplicate or unpublished question rejection.
- Single-active-attempt concurrency.
- Answer revision and ownership checks.
- Idempotent finalize.
- Reopen completed result.
- Stable result after a newer assessment version is published.

## Phase 3: Dashboard Goals, Points, and Recommendation

### Additive dashboard response

Extend `GET /api/v1/users/current/dashboard` with nullable fields:

```json
{
  "dailyGoal": {
    "targetQuestions": 20,
    "answeredQuestions": 8,
    "completed": false
  },
  "weeklyGoal": {
    "targetSessions": 5,
    "completedSessions": 3,
    "periodStart": "2026-11-23",
    "periodEnd": "2026-11-29"
  },
  "points": {
    "balance": 1250,
    "updatedAt": "2026-11-27T09:00:00Z"
  },
  "recommendation": {
    "resourceType": "TRYOUT",
    "resourceId": "uuid",
    "title": "Tryout UTBK 2027 #03",
    "reasonCode": "LOW_SCORE_TOPIC",
    "reasonLabel": "Disarankan karena skor Penalaran Kuantitatif masih dapat ditingkatkan"
  }
}
```

### Goals

- Calculate periods using `Asia/Jakarta` consistently.
- Daily answered questions count accepted answer submissions, deduplicated by attempt item and day.
- Weekly completed sessions count finalized attempts, not page visits or started attempts.
- Store versioned goal configuration by membership tier. Users cannot edit targets in the first release.
- Add indexes for user/time/status queries used by dashboard aggregation.

### Points

- Introduce an append-only points ledger rather than storing only a mutable balance.
- Ledger rows include user, event type, source ID, delta, idempotency key, occurred time, and metadata.
- Derive or transactionally maintain balance from ledger entries.
- Define earning rules separately for assessment completion, daily goal completion, tryout/practice completion, and promotional adjustments.
- Never award points twice for the same source event.
- Award completion points only for eligible free attempts that reach a valid finalized state.
- Redeem points atomically for explicit additional practice or tryout quota grants.
- Use separate ledger event types for earning, redemption, refund, expiry, and admin adjustment.
- Keep quota grants separate from the points ledger so both balance history and usable quota remain auditable.

### Recommendation

- Start with a deterministic explainable rule engine, not an opaque ranking model.
- Priority order proposal:
  1. Continue an in-progress attempt.
  2. Recommend an eligible practice source for the lowest recent subtest score.
  3. Recommend a ready tryout matching the user's target category/exam type.
  4. Fall back to the newest ready tryout.
- Return only resources the user can currently access and start.
- Persist recommendation impressions/actions only if analytics is required; the response itself can initially be computed on read.
- Keep `reasonCode` stable and construct `reasonLabel` on the backend.

### Tests

- WIB day/week boundaries.
- Deduplicated answered-question count.
- Completed-session count excludes failed/finalizing attempts.
- Points ledger idempotency and concurrent awards.
- Recommendation never returns archived, unready, or inaccessible content.
- Each recommendation reason matches the selected resource and evidence.

## Phase 4: Tryout Catalog Metadata

### Contract

Add nullable fields to each `TryoutCard`:

- `packageNumber`
- `editionYear`
- `description`

### Data model and admin flow

- Add the fields to the blueprint/package master, not the version snapshot, unless product wants metadata to change per version.
- Add admin create/update validation:
  - package number: positive integer, optional;
  - edition year: bounded four-digit year, optional;
  - description: trimmed and length-limited, optional.
- Include optimistic revision and audit reason for metadata edits.
- Do not parse these values from title or code.

### Tests

- Null fields remain backward compatible.
- Catalog filters and pagination are unchanged.
- Metadata edits increment revision and appear on catalog cards.

## Phase 5: Leaderboard Trends

### Contract

Add nullable comparison fields to `RankingEntry`, including `ownRank`:

- `previousRank`
- `rankDelta`
- `previousTotalScore`
- `scoreDelta`
- `comparisonAt`

### Data model

- Add periodic leaderboard snapshots or rank-history rows per cohort and user.
- Generate snapshots from the complete cohort ranking, never from a paginated response.
- Record a single comparison timestamp and ranking policy/version for every snapshot run.
- Keep historical rows when a user opts out, while respecting privacy in public responses.

### Rules

- Define `rankDelta = previousRank - currentRank`, so a positive value means improvement.
- Return null comparison fields when no previous snapshot exists.
- Snapshot jobs must be idempotent for the same cohort and comparison period.

### Tests

- Rank increase/decrease sign convention.
- First snapshot returns null deltas.
- Pagination does not affect trends.
- Opt-out users are not exposed publicly.
- Snapshot retries do not duplicate history.

## Cross-Cutting Work

- Add Flyway migrations after the current latest migration; never edit applied migrations.
- Add controller, service, repository interface, JDBC implementation, and DTO layers following the existing module pattern.
- Add ownership checks on every user-specific resource.
- Require CSRF protection for browser mutations and retain role guards.
- Use `Idempotency-Key` on checkout creation, assessment start/finalize, payment processing, and points awards where applicable.
- Add audit events for admin configuration, manual payment operations, assessment publication, and points adjustments.
- Update OpenAPI, backend docs, Postman collection, endpoint inventory, database dictionary, and frontend contract notes.
- Add integration tests for authorization, validation, concurrency, idempotency, and backward-compatible JSON responses.
- Add query indexes and inspect execution plans for dashboard, recommendation, and leaderboard snapshot queries.

## Proposed Implementation Order

1. Implement catalog metadata because it is additive and low risk.
2. Add nullable dashboard goal, points, and recommendation contracts with safe defaults.
3. Add membership-tier goal configuration and server-side goal calculations.
4. Add leaderboard snapshots and nullable trend fields.
5. Implement the points ledger, free-attempt earning rules, and quota redemption foundation.
6. Implement Midtrans Snap checkout, verified webhook processing, and membership activation.
7. Implement admin-managed assessment definitions and exactly-12 publication validation.
8. Implement the one-time user assessment attempt and result flow.
9. Enable deterministic recommendations after sufficient learning data exists.
10. Regenerate documentation and run the full verification suite after each independently deployable phase.

## Remaining Configuration Decisions

These values can be finalized per phase and do not block the first low-risk implementation:

1. Midtrans sandbox merchant credentials and enabled payment methods.
2. Goal values for FREE and PREMIUM memberships.
3. Points awarded for completed free practice and tryout attempts.
4. Point prices and quota amounts for practice and tryout redemptions.
5. Whether earned points expire and the expiry period.
6. Recommendation priority after unfinished activity: weakest subtest or target-matching tryout.
7. Whether catalog metadata belongs to the blueprint master or each version.
8. Whether leaderboard comparison snapshots run daily or weekly.

## Definition of Done

- Existing user endpoints remain compatible.
- No client request can choose a price, grant membership, award points, or mark payment successful.
- Assessment attempts always contain the configured 12-question snapshot.
- Dashboard engagement data is consistent across devices and uses WIB boundaries.
- Recommendation reasons are explainable and reference eligible live content.
- Catalog metadata comes from stored fields rather than title parsing.
- Leaderboard deltas come from complete historical snapshots.
- New mutations are authorized, audited, idempotent, and covered by integration tests.
