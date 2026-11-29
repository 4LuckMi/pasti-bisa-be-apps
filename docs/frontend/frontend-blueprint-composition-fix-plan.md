# Frontend Execution Plan: Tryout Blueprint Composition

## Objective

Fix the admin tryout wizard so the Composition step never appears stuck, validates difficulty quotas clearly, shows published stock before submission, and only creates a blueprint version when the composition is ready.

## Current Failure

- `questionCount` can be `20` while difficulty quotas total only `10` (`5 + 3 + 2`).
- The UI blocks navigation but does not make the blocking reason actionable near the fields.
- The UI keeps polling question sources even when the local composition is invalid.
- Draft/saved question counts are easy to confuse with published pool availability.
- A source can contain many saved questions but only a few published questions per subtest.

## Backend Contract

Use:

```http
POST /api/v1/admin/blueprints/{blueprintId}/preview-readiness
Content-Type: application/json
```

The request uses the same composition fields as version creation, without `reason`:

```json
{
  "durationSeconds": 7200,
  "scoringPolicyId": "uuid",
  "sections": [
    {
      "subtestId": "uuid",
      "questionCount": 20,
      "topicId": null,
      "sourceYear": null,
      "questionSetIds": ["uuid"],
      "difficultyQuotas": [
        { "difficulty": "EASY", "count": 5 },
        { "difficulty": "MEDIUM", "count": 10 },
        { "difficulty": "HARD", "count": 5 }
      ],
      "repeatPolicy": "RECYCLE_OLDEST"
    }
  ]
}
```

Preview now returns HTTP 200 even when difficulty totals do not match. Important response fields:

```json
{
  "ready": false,
  "validationIssues": ["DIFFICULTY_TOTAL_MISMATCH"],
  "sections": [
    {
      "questionCount": 20,
      "available": 10,
      "shortage": 10,
      "requestedDifficultyTotal": 10,
      "difficultyQuotasValid": false,
      "reasons": [
        "DIFFICULTY_TOTAL_MISMATCH",
        "INSUFFICIENT_DIFFICULTY_POOL",
        "INSUFFICIENT_POOL"
      ],
      "difficultyReadiness": [
        { "difficulty": "EASY", "requested": 5, "available": 0, "shortage": 5 },
        { "difficulty": "MEDIUM", "requested": 3, "available": 6, "shortage": 0 },
        { "difficulty": "HARD", "requested": 2, "available": 4, "shortage": 0 }
      ]
    }
  ]
}
```

Version creation remains strict:

```http
POST /api/v1/admin/blueprints/{blueprintId}/versions
```

For a quota mismatch it returns HTTP 400:

```json
{
  "code": "INVALID_DIFFICULTY_ALLOCATION",
  "message": "Difficulty counts total 10 but section questionCount is 20",
  "fieldErrors": {
    "sections[0].difficultyQuotas": "Total must equal questionCount (20)"
  }
}
```

## Implementation Tasks

### 1. Local quota validation

- Calculate `difficultyTotal = easy + medium + hard` for every section.
- Treat all three blank/zero values as "all difficulties"; send `difficultyQuotas: []`.
- If any quota is positive, require the positive quota total to equal `questionCount`.
- Show `Total kuota: 10 dari 20` directly above or below the three fields.
- Use error text: `Total kuota kesulitan harus 20. Saat ini 10.`
- Highlight all three quota fields as one invalid field group.

### 2. Navigation behavior

- Keep the Step 3 button disabled while local validation fails.
- Always show a visible explanation beside the disabled button.
- Do not silently ignore clicks.
- Move/focus the first invalid section when the user tries to continue.

### 3. Preview readiness

- Debounce preview calls by 300-500 ms after composition changes.
- Do not call preview while required IDs or numeric values are missing.
- Local quota mismatch may still call preview when the form is otherwise complete, because preview now returns diagnostic details.
- Cancel or ignore stale preview responses when newer form state exists.
- Show loading, success, validation failure, and network failure as distinct states.

### 4. Published stock display

- For each section, display `available / questionCount` using preview response values.
- Display a row for EASY, MEDIUM, and HARD using `difficultyReadiness`.
- Label counts as `soal terbit`, not `soal tersimpan`.
- Render shortages prominently, for example `Kurang 5 soal mudah terbit`.
- Map backend reasons:
  - `DIFFICULTY_TOTAL_MISMATCH`: total quota does not match section count.
  - `INSUFFICIENT_DIFFICULTY_POOL`: one or more requested difficulty pools are short.
  - `INSUFFICIENT_POOL`: total eligible published pool is short.
  - `SOURCE_INACTIVE`: selected source is inactive.
  - `SOURCE_USAGE_MISMATCH`: source cannot be used for tryout.
  - `SUBTEST_INACTIVE` / `TOPIC_INACTIVE`: taxonomy scope is inactive.

### 5. Source selection

- Show source metadata and published readiness separately from saved/draft counts.
- Do not assume selecting two sources doubles usable stock; use preview values as authority.
- Keep `Baca subtes dari sumber`, but merge duplicate subtests and source IDs deterministically.
- Avoid adding the same source ID twice to one section.

### 6. Step 3 eligibility

Allow navigation to "Periksa & terbitkan" only when:

- Every section passes local validation.
- The latest preview response belongs to the current form state.
- `preview.ready === true`.
- `preview.validationIssues` is empty.
- Every section has `shortage === 0` and `difficultyQuotasValid === true`.

### 7. Version creation

- On Step 3 confirmation, create the version with an `Idempotency-Key`.
- Reuse the exact composition that produced the successful preview.
- Map `fieldErrors["sections[n].difficultyQuotas"]` back to the matching section.
- If backend returns `POOL_NOT_READY`, return to Step 2 and refresh preview because publication stock may have changed.

### 8. Polling cleanup

- Stop source polling when leaving the wizard or when the component unmounts.
- Do not poll every selected source continuously while the form is locally invalid.
- Prefer one refresh after publish actions and a controlled interval only while publication is actively changing.

## UX Acceptance Criteria

- A section with 20 questions and quotas 5/3/2 immediately shows `10 dari 20` and cannot continue.
- Clearing all quotas switches to "Semua tingkat kesulitan" and sends an empty quota array.
- A requested EASY quota with zero published EASY stock shows the exact shortage.
- The user always sees why Step 3 is unavailable.
- A ready composition reaches Step 3 and creates exactly one draft version.
- Repeated clicks or retries do not create duplicate versions.

## Test Cases

1. `questionCount=20`, quotas `5/3/2`: local error and preview issue.
2. `questionCount=20`, quotas `5/10/5`: total valid; readiness depends on stock.
3. All quotas blank: request sends `[]` and uses all difficulties.
4. EASY requested but unavailable: exact EASY shortage shown.
5. Total pool below section count: `INSUFFICIENT_POOL` shown.
6. Preview response arrives after form changes: stale response ignored.
7. Backend field error targets the correct section quota group.
8. Successful preview followed by version creation uses identical payload.
9. Double submit with the same idempotency key creates one version.
10. Component unmount stops polling and pending preview updates.

## Definition of Done

- No click can fail silently.
- Preview is the source of truth for published pool readiness.
- Saved/draft counts are not presented as usable tryout stock.
- Local and backend validation messages agree.
- The complete wizard works from Information through Review & Publish on desktop and mobile.
