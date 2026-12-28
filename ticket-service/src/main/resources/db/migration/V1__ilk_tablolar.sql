-- ticket-service ilk tablolar (TCK-01)
-- Konum: ticket-service/src/main/resources/db/migration/V1__ilk_tablolar.sql
-- Para: kuruş cinsinden bigint. Zaman: timestamptz (UTC).

-- Event servisinden EventPublished ile gelen etkinlik kopyası (TCK-02 doldurur)
CREATE TABLE event_copy (
    event_id      uuid         PRIMARY KEY,
    organizer_id  uuid         NOT NULL,
    title         varchar(200) NOT NULL,
    starts_at     timestamptz  NOT NULL,
    received_at   timestamptz  NOT NULL DEFAULT now()
);

-- Bilet türü ve stok
CREATE TABLE ticket_type (
    id              uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    event_id        uuid         NOT NULL REFERENCES event_copy (event_id),
    name            varchar(100) NOT NULL,
    price           bigint       NOT NULL CHECK (price >= 0),
    currency        varchar(3)      NOT NULL DEFAULT 'TRY',
    total_quantity  integer      NOT NULL CHECK (total_quantity > 0),
    available       integer      NOT NULL,
    created_at      timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT ticket_type_available_range CHECK (available >= 0 AND available <= total_quantity),
    CONSTRAINT ticket_type_event_name_unique UNIQUE (event_id, name)
);

-- 10 dakikalık rezervasyon; her sipariş için en fazla bir tane
CREATE TABLE reservation (
    id              uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id        uuid         NOT NULL,
    user_id         uuid         NOT NULL,
    ticket_type_id  uuid         REFERENCES ticket_type (id),
    quantity        integer      NOT NULL CHECK (quantity BETWEEN 1 AND 10),
    amount          bigint       CHECK (amount >= 0),
    currency        varchar(3),
    status          varchar(16)  NOT NULL,
    failure_reason  varchar(32),
    expires_at      timestamptz,
    created_at      timestamptz  NOT NULL DEFAULT now(),
    updated_at      timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT reservation_order_unique UNIQUE (order_id),
    CONSTRAINT reservation_status_valid CHECK (status IN ('RESERVED', 'SOLD', 'RELEASED', 'EXPIRED', 'FAILED')),
    CONSTRAINT reservation_failed_has_reason CHECK ((status = 'FAILED') = (failure_reason IS NOT NULL)),
    CONSTRAINT reservation_active_has_details CHECK (status = 'FAILED' OR (ticket_type_id IS NOT NULL AND amount IS NOT NULL AND currency IS NOT NULL AND expires_at IS NOT NULL))
);

-- Süre dolma görevi yalnızca açık rezervasyonları tarar (TCK-05)
CREATE INDEX reservation_open_expires_idx
    ON reservation (expires_at)
    WHERE status = 'RESERVED';

-- Satılmış biletler (TCK-06)
CREATE TABLE ticket (
    id              uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    reservation_id  uuid         NOT NULL REFERENCES reservation (id),
    user_id         uuid         NOT NULL,
    ticket_type_id  uuid         NOT NULL REFERENCES ticket_type (id),
    ticket_code     varchar(64)  NOT NULL,
    issued_at       timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT ticket_code_unique UNIQUE (ticket_code)
);

CREATE INDEX ticket_user_idx ON ticket (user_id);

-- İşlenmiş mesajlar: aynı messageId ikinci kez işlenmez
CREATE TABLE processed_message (
    message_id    varchar(64)  PRIMARY KEY,
    processed_at  timestamptz  NOT NULL DEFAULT now()
);

-- Gönderilecek mesajlar (docs/mimari-akis.md -> Outbox)
CREATE TABLE outbox (
    id           bigserial    PRIMARY KEY,
    message_id   varchar(64)  NOT NULL UNIQUE,
    topic        varchar(100) NOT NULL,
    message_key  varchar(100) NOT NULL,
    payload      jsonb        NOT NULL,
    created_at   timestamptz  NOT NULL DEFAULT now(),
    sent_at      timestamptz
);

CREATE INDEX outbox_unsent_idx ON outbox (id) WHERE sent_at IS NULL;