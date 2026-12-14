ALTER TABLE purchase_order
    ADD COLUMN checkout_claim_until TIMESTAMPTZ,
    ADD COLUMN reconcile_after TIMESTAMPTZ NOT NULL DEFAULT (now() + interval '1 minute');

CREATE INDEX purchase_order_midtrans_reconcile_idx ON purchase_order(reconcile_after, id)
    WHERE provider='MIDTRANS' AND status='PENDING' AND provider_order_id=id::text;
