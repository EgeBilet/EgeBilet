-- order_id benzersizdir: bir siparişin tek ödemesi olur.
-- amount kuruş cinsindendir. Kart bilgisi saklanmaz.
CREATE TABLE payments (
    id                 UUID PRIMARY KEY,
    order_id           UUID         NOT NULL UNIQUE,
    user_id            UUID         NOT NULL,
    amount             BIGINT       NOT NULL CHECK (amount > 0),
    currency           VARCHAR(3)   NOT NULL,
    status             VARCHAR(20)  NOT NULL
        CHECK (status IN ('PENDING', 'SUCCEEDED', 'FAILED', 'CANCELLED', 'REFUNDED')),
    provider_reference VARCHAR(255) UNIQUE,
    created_at         TIMESTAMPTZ  NOT NULL
);
