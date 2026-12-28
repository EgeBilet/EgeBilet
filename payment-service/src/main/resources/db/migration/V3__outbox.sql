-- Sağlayıcının ödeme kimliği; iade için gerekir.
ALTER TABLE payments ADD COLUMN provider_payment_id VARCHAR(255);

-- Kafka'ya gönderilecek mesajlar; durum değişikliğiyle aynı işlemde yazılır (docs/mimari-akis.md).
CREATE TABLE outbox (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    message_id  UUID         NOT NULL UNIQUE,
    topic       VARCHAR(100) NOT NULL,
    message_key VARCHAR(100) NOT NULL,
    payload     TEXT         NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    sent_at     TIMESTAMPTZ
);

CREATE INDEX outbox_unsent ON outbox (id) WHERE sent_at IS NULL;
