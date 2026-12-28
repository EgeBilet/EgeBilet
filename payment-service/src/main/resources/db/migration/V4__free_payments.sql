-- Ücretsiz bilet: tutar 0 olabilir, eksi olamaz.
ALTER TABLE payments DROP CONSTRAINT payments_amount_check;
ALTER TABLE payments ADD CONSTRAINT payments_amount_check CHECK (amount >= 0);
