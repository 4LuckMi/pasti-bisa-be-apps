-- Pengaturan tampilan voucher ke siswa. Voucher lama sengaja tetap tersembunyi.
-- repeat_after_days: hari sampai banner yang ditutup muncul lagi. NULL berarti tidak muncul lagi.
ALTER TABLE voucher
    ADD COLUMN show_to_students BOOLEAN NOT NULL DEFAULT false,
    ADD COLUMN show_banner BOOLEAN NOT NULL DEFAULT true,
    ADD COLUMN show_popup BOOLEAN NOT NULL DEFAULT true,
    ADD COLUMN repeat_after_days INTEGER DEFAULT 3 CHECK (repeat_after_days BETWEEN 1 AND 365),
    ADD CONSTRAINT voucher_display_place_check CHECK (NOT show_to_students OR show_banner OR show_popup);
