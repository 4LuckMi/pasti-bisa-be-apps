CREATE TABLE voucher (
    id UUID PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE CHECK (code ~ '^[A-Z0-9][A-Z0-9_-]{1,39}$'),
    plan_id UUID NOT NULL REFERENCES plan(id),
    discount_minor BIGINT NOT NULL CHECK (discount_minor > 0),
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ NOT NULL CHECK (ends_at > starts_at),
    total_quota INTEGER NOT NULL CHECK (total_quota > 0),
    per_account_limit INTEGER NOT NULL CHECK (per_account_limit BETWEEN 1 AND total_quota),
    active BOOLEAN NOT NULL,
    archived_at TIMESTAMPTZ CHECK (archived_at IS NULL OR NOT active),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE voucher_redemption (
    order_id UUID PRIMARY KEY REFERENCES purchase_order(id),
    voucher_id UUID NOT NULL REFERENCES voucher(id),
    code_snapshot VARCHAR(40) NOT NULL,
    original_amount_minor BIGINT NOT NULL,
    discount_minor BIGINT NOT NULL CHECK (discount_minor > 0 AND discount_minor < original_amount_minor),
    status VARCHAR(12) NOT NULL CHECK (status IN ('RESERVED', 'USED', 'RELEASED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX voucher_redemption_quota_idx ON voucher_redemption(voucher_id, status, order_id)
    WHERE status IN ('RESERVED', 'USED');
