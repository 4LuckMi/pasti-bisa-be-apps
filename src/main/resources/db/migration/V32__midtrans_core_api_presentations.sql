ALTER TABLE purchase_order
    ADD COLUMN payment_flow VARCHAR(24) NOT NULL DEFAULT 'SNAP_REDIRECT',
    ADD COLUMN presentation_type VARCHAR(32);

ALTER TABLE purchase_order
    ADD CONSTRAINT purchase_order_payment_flow_check
        CHECK (payment_flow IN ('SNAP_REDIRECT', 'CORE_API')),
    ADD CONSTRAINT purchase_order_presentation_type_check
        CHECK (presentation_type IS NULL OR presentation_type IN (
            'QR_CODE', 'VIRTUAL_ACCOUNT', 'BILL_PAYMENT', 'E_WALLET'
        ));

CREATE TABLE payment_presentation (
    order_id UUID PRIMARY KEY REFERENCES purchase_order(id) ON DELETE CASCADE,
    presentation_type VARCHAR(32) NOT NULL CHECK (presentation_type IN (
        'QR_CODE', 'VIRTUAL_ACCOUNT', 'BILL_PAYMENT', 'E_WALLET'
    )),
    bank VARCHAR(16),
    account_number VARCHAR(64),
    biller_code VARCHAR(32),
    bill_key VARCHAR(64),
    qr_action_url VARCHAR(1000),
    deeplink_url VARCHAR(1000),
    fallback_url VARCHAR(1000),
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (
        (presentation_type = 'QR_CODE' AND qr_action_url IS NOT NULL
            AND bank IS NULL AND account_number IS NULL AND biller_code IS NULL AND bill_key IS NULL
            AND deeplink_url IS NULL AND fallback_url IS NULL)
        OR
        (presentation_type = 'VIRTUAL_ACCOUNT' AND bank IS NOT NULL AND account_number IS NOT NULL
            AND biller_code IS NULL AND bill_key IS NULL AND qr_action_url IS NULL
            AND deeplink_url IS NULL AND fallback_url IS NULL)
        OR
        (presentation_type = 'BILL_PAYMENT' AND biller_code IS NOT NULL AND bill_key IS NOT NULL
            AND bank IS NULL AND account_number IS NULL AND qr_action_url IS NULL
            AND deeplink_url IS NULL AND fallback_url IS NULL)
        OR
        (presentation_type = 'E_WALLET' AND (deeplink_url IS NOT NULL OR fallback_url IS NOT NULL)
            AND bank IS NULL AND account_number IS NULL AND biller_code IS NULL AND bill_key IS NULL
            AND qr_action_url IS NULL)
    )
);
