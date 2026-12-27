ALTER TABLE payments ADD COLUMN payment_url VARCHAR(1000);
ALTER TABLE payments ADD COLUMN expires_at TIMESTAMPTZ NOT NULL DEFAULT now();
ALTER TABLE payments ALTER COLUMN expires_at DROP DEFAULT;

-- İşlenen mesajlar; aynı messageId ikinci kez işlenmez.
CREATE TABLE processed_messages (
    message_id   UUID PRIMARY KEY,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
