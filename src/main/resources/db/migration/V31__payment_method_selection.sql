ALTER TABLE purchase_order
    ADD COLUMN selected_payment_method VARCHAR(32);

ALTER TABLE purchase_order
    ADD CONSTRAINT purchase_order_selected_payment_method_check
    CHECK (selected_payment_method IS NULL OR selected_payment_method IN (
        'QRIS',
        'BCA_VA',
        'BNI_VA',
        'BRI_VA',
        'MANDIRI_BILL',
        'GOPAY',
        'SHOPEEPAY',
        'CREDIT_CARD'
    ));
